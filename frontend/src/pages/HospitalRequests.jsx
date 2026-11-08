import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api.js'
import { Alert, BLOOD_GROUPS, Field, RequestStatusBadge, UrgencyBadge, URGENCIES, fmtDate, todayISO } from '../components/ui.jsx'

const EMPTY = { bloodGroup: '', unitsNeeded: 1, urgency: 'NORMAL', neededBy: '', notes: '' }
const FILTERS = [['ALL', 'All'], ['OPEN', 'Open'], ['FULFILLED', 'Fulfilled'], ['CANCELLED', 'Cancelled']]

export default function HospitalRequests() {
  const [hospital, setHospital] = useState(undefined) // undefined = loading, null = none
  const [list, setList] = useState([])
  const [offers, setOffers] = useState([])
  const [filter, setFilter] = useState('ALL')
  const [form, setForm] = useState(null)               // null = form closed
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    try {
      const h = await api('/hospitals/mine').catch((e) => { if (e.status === 404) return null; throw e })
      setHospital(h)
      setList(await api('/hospitals/requests'))
      setOffers(await api('/hospitals/requests/offers'))
    } catch (e) { setError(e.message); setHospital((cur) => (cur === undefined ? null : cur)) }
  }, [])
  useEffect(() => {
    load()
    const timer = setInterval(load, 10000)
    return () => clearInterval(timer)
  }, [load])

  const open = (r) => {
    setError(''); setFields({}); setNotice('')
    setEditingId(r?.id ?? null)
    setForm(r ? { bloodGroup: r.bloodGroup, unitsNeeded: r.unitsNeeded, urgency: r.urgency, neededBy: r.neededBy, notes: r.notes ?? '' } : { ...EMPTY })
  }
  const set = (k, v) => setForm((f) => ({ ...f, [k]: v }))

  async function submit(e) {
    e.preventDefault()
    setError(''); setFields({}); setBusy(true)
    const body = { ...form, bloodGroup: form.bloodGroup || null, unitsNeeded: form.unitsNeeded === '' ? null : Number(form.unitsNeeded), neededBy: form.neededBy || null }
    try {
      await api(editingId ? `/hospitals/requests/${editingId}` : '/hospitals/requests', { method: editingId ? 'PUT' : 'POST', body })
      setNotice(editingId ? 'Request updated.' : 'Your blood request is now published.')
      setForm(null); setEditingId(null); await load()
    } catch (err) { setError(err.message); setFields(err.fields || {}) } finally { setBusy(false) }
  }

  async function close(r, status) {
    const msg = status === 'FULFILLED' ? 'Mark this request as fulfilled?' : 'Cancel this request?'
    if (!window.confirm(msg)) return
    setError(''); setNotice('')
    try { await api(`/hospitals/requests/${r.id}/status`, { method: 'PATCH', body: { status } }); await load() }
    catch (e) { setError(e.message) }
  }

  if (hospital === undefined) return <p className="muted">Loading…</p>

  const verified = hospital?.status === 'VERIFIED'
  const shown = list.filter((r) => filter === 'ALL' || r.status === filter)

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Blood requests</h1>
          <p className="muted">Publish the blood your patients need. Donors are notified in the mobile app.</p>
        </div>
        {verified && !form && <button className="btn btn-primary" onClick={() => open(null)}>+ New request</button>}
      </div>

      <Alert>{error}</Alert>
      <Alert kind="success">{notice}</Alert>
      {!hospital && <Alert kind="info">You have not registered a hospital yet. <Link to="/hospital">Register your hospital</Link> first.</Alert>}
      {hospital && !verified && (
        <Alert kind="info">
          Your hospital is <b>{hospital.status === 'PENDING' ? 'waiting for verification' : 'rejected'}</b>. You can publish blood requests once an administrator has verified it.
          {' '}<Link to="/hospital">View status</Link>
        </Alert>
      )}

      {form && (
        <form className="card" onSubmit={submit} noValidate>
          <h2>{editingId ? 'Edit request' : 'New blood request'}</h2>
          <Field label="Blood group" error={fields.bloodGroup}>
            <div className="groups">
              {BLOOD_GROUPS.map(([v, l]) => <button type="button" key={v} className={form.bloodGroup === v ? 'on' : ''} onClick={() => set('bloodGroup', v)}>{l}</button>)}
            </div>
          </Field>
          <div className="row2">
            <Field label="Units needed" htmlFor="units" error={fields.unitsNeeded}>
              <input id="units" type="number" min="1" max="50" value={form.unitsNeeded} onChange={(e) => set('unitsNeeded', e.target.value)} />
            </Field>
            <Field label="Needed by" htmlFor="needed" error={fields.neededBy}>
              <input id="needed" type="date" min={todayISO()} value={form.neededBy} onChange={(e) => set('neededBy', e.target.value)} />
            </Field>
          </div>
          <Field label="Urgency">
            <div className="segmented three">
              {URGENCIES.map(([v, l]) => <button type="button" key={v} className={`${form.urgency === v ? 'on' : ''} u-${v.toLowerCase()}`} onClick={() => set('urgency', v)}>{l}</button>)}
            </div>
          </Field>
          <Field label="Notes (optional)" htmlFor="notes" error={fields.notes}>
            <textarea id="notes" rows="3" maxLength="500" value={form.notes} onChange={(e) => set('notes', e.target.value)} placeholder="Context for donors: ward, surgery, contact person…" />
          </Field>
          <div className="actions">
            <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : editingId ? 'Save changes' : 'Publish request'}</button>
            <button type="button" className="btn btn-outline" onClick={() => { setForm(null); setEditingId(null) }}>Cancel</button>
          </div>
        </form>
      )}

      {hospital && (
        <>
          <div className="tabs" role="tablist">
            {FILTERS.map(([v, l]) => (
              <button key={v} role="tab" aria-selected={filter === v} className={filter === v ? 'on' : ''} onClick={() => setFilter(v)}>
                {l} <span>{v === 'ALL' ? list.length : list.filter((r) => r.status === v).length}</span>
              </button>
            ))}
          </div>
          {shown.length === 0 && <div className="empty">{list.length === 0 ? 'No blood request yet.' : 'No request in this category.'}</div>}
          {shown.map((r) => (
            <article key={r.id} className={`req ${r.status === 'OPEN' && !r.expired ? '' : 'closed'}`}>
              <div className="bg" aria-label={`Blood group ${r.bloodGroupLabel}`}>{r.bloodGroupLabel}</div>
              <div className="req-body">
                <div className="req-title">
                  <b>{r.unitsNeeded} unit{r.unitsNeeded > 1 ? 's' : ''}</b>
                  <UrgencyBadge urgency={r.urgency} />
                  <RequestStatusBadge request={r} />
                </div>
                <div className="muted small">Needed by {fmtDate(r.neededBy)} · published {fmtDate(r.createdAt)}</div>
                {r.notes && <p className="req-notes">{r.notes}</p>}
                {r.cancelledByAdmin && <p className="small err-text">Cancelled by an administrator: {r.cancelReason}</p>}
                <DonorOffers offers={offers.filter((o) => o.requestId === r.id)} open={r.status === 'OPEN'} />
              </div>
              {r.status === 'OPEN' && (
                <div className="req-actions">
                  <button className="btn btn-outline btn-sm" onClick={() => open(r)}>Edit</button>
                  <button className="btn btn-primary btn-sm" onClick={() => close(r, 'FULFILLED')}>Mark fulfilled</button>
                  <button className="btn btn-outline btn-sm" onClick={() => close(r, 'CANCELLED')}>Cancel</button>
                </div>
              )}
            </article>
          ))}
        </>
      )}
    </>
  )
}

function DonorOffers({ offers, open }) {
  const accepted = offers.filter((o) => o.status === 'ACCEPTED')
  const declined = offers.filter((o) => o.status === 'DECLINED').length
  const waiting = offers.some((o) => o.status === 'PENDING')
  return (
    <div className="offers small">
      {accepted.map((o) => (
        <div key={o.id}>
          ✅ <b>{o.donorName}</b> accepted{o.donorPhone ? ` · ${o.donorPhone}` : ''}
          {o.donorLatitude != null && (
            <details>
              <summary>Show donor location</summary>
              <iframe
                className="offer-map" title={`Location of ${o.donorName}`} loading="lazy"
                src={`https://maps.google.com/maps?q=${o.donorLatitude},${o.donorLongitude}&z=15&output=embed`}
              />
              <a href={`https://www.google.com/maps?q=${o.donorLatitude},${o.donorLongitude}`} target="_blank" rel="noreferrer">Open in Google Maps</a>
            </details>
          )}
        </div>
      ))}
      {open && accepted.length === 0 && (
        <div className="muted">
          {waiting ? 'Waiting for a donor to answer…' : offers.length ? 'No donor available right now.' : 'No matching donor with a saved location yet.'}
          {declined > 0 && ` (${declined} declined)`}
        </div>
      )}
    </div>
  )
}
