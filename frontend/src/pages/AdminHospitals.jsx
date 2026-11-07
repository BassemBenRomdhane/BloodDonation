import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { Alert, Badge } from '../components/ui.jsx'

export default function AdminHospitals() {
  const [pending, setPending] = useState([])
  const [reviewed, setReviewed] = useState([])
  const [stats, setStats] = useState(null)
  const [selectedId, setSelectedId] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    try {
      const [p, r, s] = await Promise.all([api('/admin/hospitals/pending'), api('/admin/hospitals/reviewed'), api('/admin/stats')])
      setPending(p); setReviewed(r); setStats(s)
      setSelectedId((cur) => (p.some((h) => h.id === cur) ? cur : p[0]?.id ?? null))
    } catch (e) { setError(e.message) } finally { setLoading(false) }
  }, [])
  useEffect(() => { load() }, [load])

  const selected = pending.find((h) => h.id === selectedId)

  async function decide(decision) {
    setBusy(true); setError(''); setNotice('')
    try {
      const h = await api(`/admin/hospitals/${selected.id}/decision`, { method: 'POST', body: { decision } })
      setNotice(`${h.name} is now ${h.status === 'VERIFIED' ? 'verified and can publish blood requests' : 'rejected'}.`)
      await load()
    } catch (e) { setError(e.message) } finally { setBusy(false) }
  }

  return (
    <>
      <h1>Hospital verification</h1>
      <p className="muted">Approve hospitals before they can publish blood requests.</p>
      <Alert>{error}</Alert>
      <Alert kind="success">{notice}</Alert>

      {stats && (
        <div className="stats">
          <Stat n={stats.pendingHospitals} label="Pending" tone="warn" />
          <Stat n={stats.verifiedHospitals} label="Verified" tone="ok" />
          <Stat n={stats.rejectedHospitals} label="Rejected" tone="err" />
          <Stat n={stats.totalUsers} label="Users" />
          <Stat n={stats.blockedUsers} label="Blocked" tone="off" />
        </div>
      )}

      <div className="split">
        <section>
          <h2>Pending ({pending.length})</h2>
          {loading ? <p className="muted">Loading…</p> : pending.length === 0 ? (
            <div className="empty">No hospital is waiting for verification.</div>
          ) : pending.map((h) => (
            <button key={h.id} className={`item ${h.id === selectedId ? 'selected' : ''}`} onClick={() => setSelectedId(h.id)}>
              <strong>{h.name}</strong><span className="muted small">📍 {h.address}</span>
            </button>
          ))}

          <h2 className="mt">Reviewed</h2>
          {reviewed.length === 0 && !loading && <div className="empty">Nothing reviewed yet.</div>}
          {reviewed.map((h) => (
            <div key={h.id} className="item static">
              <strong>{h.name} <Badge status={h.status} /></strong>
              <span className="muted small">{h.address}</span>
            </div>
          ))}
        </section>

        <section>
          {selected && (
            <div className="card detail">
              <h2>{selected.name}</h2>
              <dl>
                <dt>Address</dt><dd>{selected.address}</dd>
                <dt>GPS</dt><dd>{selected.latitude}, {selected.longitude}</dd>
                <dt>Phone</dt><dd>{selected.phone}</dd>
                <dt>Registered by</dt><dd>{selected.ownerName} <span className="muted small">({selected.ownerEmail})</span></dd>
                <dt>Status</dt><dd><Badge status={selected.status} /></dd>
              </dl>
              <div className="actions">
                <button className="btn btn-primary" disabled={busy} onClick={() => decide('APPROVE')}>Approve hospital</button>
                <button className="btn btn-outline" disabled={busy} onClick={() => decide('REJECT')}>Reject hospital</button>
              </div>
            </div>
          )}
        </section>
      </div>
    </>
  )
}

const Stat = ({ n, label, tone = '' }) => <div className={`stat ${tone}`}><b>{n}</b><span>{label}</span></div>
