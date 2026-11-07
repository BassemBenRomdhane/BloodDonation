import { useCallback, useEffect, useState } from 'react'
import { api, download } from '../api.js'
import Pagination from '../components/Pagination.jsx'
import TimelineChart from '../components/TimelineChart.jsx'
import { Alert, BLOOD_GROUPS, RequestStatusBadge, UrgencyBadge, URGENCIES, fmtDate } from '../components/ui.jsx'

export default function AdminRequests() {
  const [stats, setStats] = useState(null)
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const [timeline, setTimeline] = useState([])
  const [days, setDays] = useState(30)
  const [exporting, setExporting] = useState(false)
  const [filters, setFilters] = useState({ status: '', bloodGroup: '', urgency: '', q: '' })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [target, setTarget] = useState(null)   // request being cancelled
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)

  const query = (f) => new URLSearchParams(Object.entries(f).filter(([, v]) => v)).toString()

  const load = useCallback(async (f, p, d) => {
    const qs = query({ ...f, page: p, size: 10 })
    try {
      const [l, s, t] = await Promise.all([api(`/admin/requests?${qs}`), api('/admin/requests/stats'), api(`/admin/requests/timeline?days=${d}`)])
      setData(l); setStats(s); setTimeline(t); setError('')
    } catch (e) { setError(e.message) } finally { setLoading(false) }
  }, [])
  useEffect(() => { const t = setTimeout(() => load(filters, page, days), 250); return () => clearTimeout(t) }, [filters, page, days, load])

  async function exportCsv() {
    setExporting(true); setError('')
    try { const qs = query(filters); await download(`/admin/requests/export${qs ? `?${qs}` : ''}`, 'blood-requests.csv') }
    catch (e) { setError(e.message) } finally { setExporting(false) }
  }

  const setF = (k) => (e) => { setPage(0); setFilters((f) => ({ ...f, [k]: e.target.value })) }
  const list = data?.content ?? []
  const hasFilter = Object.values(filters).some(Boolean)
  const maxGroup = stats ? Math.max(1, ...Object.values(stats.openByBloodGroup)) : 1

  async function cancel(e) {
    e.preventDefault()
    setBusy(true); setError('')
    try {
      await api(`/admin/requests/${target.id}/cancel`, { method: 'POST', body: { reason } })
      setNotice(`Request from ${target.hospitalName} (${target.bloodGroupLabel}) was cancelled.`)
      setTarget(null); setReason(''); await load(filters, page, days)
    } catch (err) { setError(err.fields?.reason || err.message) } finally { setBusy(false) }
  }

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Blood requests</h1>
          <p className="muted">Supervise every request published by verified hospitals and cancel the ones that break the rules.</p>
        </div>
        <button className="btn btn-outline" onClick={exportCsv} disabled={exporting}>{exporting ? 'Exporting…' : '⬇ Export CSV'}</button>
      </div>
      <Alert>{error}</Alert>
      <Alert kind="success">{notice}</Alert>

      {stats && (
        <>
          <div className="stats four">
            <div className="stat ok"><b>{stats.open}</b><span>Open requests</span></div>
            <div className="stat err"><b>{stats.urgentOpen}</b><span>Urgent or critical</span></div>
            <div className="stat info"><b>{stats.fulfilled}</b><span>Fulfilled</span></div>
            <div className="stat off"><b>{stats.cancelled}</b><span>Cancelled</span></div>
          </div>
          <div className="card">
            <h2>Open requests by blood group</h2>
            <div className="bars">
              {Object.entries(stats.openByBloodGroup).map(([g, n]) => (
                <div className="bar" key={g} title={`${g}: ${n} open`}>
                  <span className="bar-n">{n}</span>
                  <div className="bar-fill" style={{ height: `${(n / maxGroup) * 100}%` }} />
                  <span className="bar-l">{g}</span>
                </div>
              ))}
            </div>
          </div>
        </>
      )}

      <div className="card">
        <div className="chart-head">
          <h2>Activity</h2>
          <div className="tabs compact" role="tablist" aria-label="Period">
            {[7, 30, 90].map((d) => <button key={d} role="tab" aria-selected={days === d} className={days === d ? 'on' : ''} onClick={() => setDays(d)}>{d} days</button>)}
          </div>
        </div>
        <TimelineChart points={timeline} />
      </div>

      <div className="filters card">
        <div className="field"><label htmlFor="q">Hospital</label><input id="q" placeholder="Name or city" value={filters.q} onChange={setF('q')} /></div>
        <div className="field"><label htmlFor="fs">Status</label>
          <select id="fs" value={filters.status} onChange={setF('status')}><option value="">All</option><option value="OPEN">Open</option><option value="FULFILLED">Fulfilled</option><option value="CANCELLED">Cancelled</option></select></div>
        <div className="field"><label htmlFor="fg">Blood group</label>
          <select id="fg" value={filters.bloodGroup} onChange={setF('bloodGroup')}><option value="">All</option>{BLOOD_GROUPS.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select></div>
        <div className="field"><label htmlFor="fu">Urgency</label>
          <select id="fu" value={filters.urgency} onChange={setF('urgency')}><option value="">All</option>{URGENCIES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select></div>
        {hasFilter && <button className="btn btn-outline btn-sm clear" onClick={() => { setPage(0); setFilters({ status: '', bloodGroup: '', urgency: '', q: '' }) }}>Clear</button>}
      </div>

      <div className="card table-card">
        <table>
          <thead><tr><th>Group</th><th>Hospital</th><th>Units</th><th>Urgency</th><th>Needed by</th><th>Status</th><th /></tr></thead>
          <tbody>
            {list.map((r) => (
              <tr key={r.id}>
                <td><span className="bg sm">{r.bloodGroupLabel}</span></td>
                <td><b>{r.hospitalName}</b><div className="muted small">{r.hospitalAddress}</div>{r.notes && <div className="small note">“{r.notes}”</div>}</td>
                <td>{r.unitsNeeded}</td>
                <td><UrgencyBadge urgency={r.urgency} /></td>
                <td>{fmtDate(r.neededBy)}</td>
                <td><RequestStatusBadge request={r} />{r.cancelledByAdmin && <div className="small err-text">{r.cancelReason}</div>}</td>
                <td className="right">{r.status === 'OPEN' && <button className="btn btn-outline btn-sm" onClick={() => { setTarget(r); setReason(''); setNotice('') }}>Cancel</button>}</td>
              </tr>
            ))}
            {!loading && list.length === 0 && <tr><td colSpan="7" className="empty-cell">{hasFilter ? 'No request matches these filters.' : 'No blood request has been published yet.'}</td></tr>}
          </tbody>
        </table>
      </div>

      <Pagination data={data} onPage={setPage} />

      {target && (
        <div className="modal" role="dialog" aria-modal="true" aria-labelledby="mt" onClick={() => setTarget(null)}>
          <form className="card modal-card" onSubmit={cancel} onClick={(e) => e.stopPropagation()}>
            <h2 id="mt">Cancel this request?</h2>
            <p className="muted">{target.unitsNeeded} unit(s) of <b>{target.bloodGroupLabel}</b> requested by <b>{target.hospitalName}</b>. The hospital will see your reason.</p>
            <div className="field">
              <label htmlFor="reason">Reason</label>
              <textarea id="reason" rows="3" maxLength="300" value={reason} onChange={(e) => setReason(e.target.value)} autoFocus required />
            </div>
            <div className="actions">
              <button className="btn btn-primary" disabled={busy || !reason.trim()}>{busy ? 'Cancelling…' : 'Cancel request'}</button>
              <button type="button" className="btn btn-outline" onClick={() => setTarget(null)}>Keep it</button>
            </div>
          </form>
        </div>
      )}
    </>
  )
}
