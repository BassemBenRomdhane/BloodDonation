import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import { Alert } from '../components/ui.jsx'
import Pagination from '../components/Pagination.jsx'

const ACTIONS = {
  HOSPITAL_APPROVED: ['Hospital approved', 'ok'], HOSPITAL_REJECTED: ['Hospital rejected', 'err'],
  USER_BLOCKED: ['User blocked', 'off'], USER_UNBLOCKED: ['User unblocked', 'ok'],
  REQUEST_CANCELLED_BY_ADMIN: ['Request cancelled', 'warn'],
}
const fmt = (d) => new Date(d).toLocaleString('en-GB', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' })

export default function AdminAudit() {
  const [action, setAction] = useState('')
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  const load = useCallback(async (a, p) => {
    try { setData(await api(`/admin/audit?page=${p}&size=15${a ? `&action=${a}` : ''}`)); setError('') }
    catch (e) { setError(e.message) } finally { setLoading(false) }
  }, [])
  useEffect(() => { load(action, page) }, [action, page, load])

  const rows = data?.content ?? []
  return (
    <>
      <h1>Audit log</h1>
      <p className="muted">Every administrator decision: who did what, and when.</p>
      <div className="field narrow-field">
        <label htmlFor="fa">Action</label>
        <select id="fa" value={action} onChange={(e) => { setAction(e.target.value); setPage(0) }}>
          <option value="">All actions</option>
          {Object.entries(ACTIONS).map(([v, [l]]) => <option key={v} value={v}>{l}</option>)}
        </select>
      </div>
      <Alert>{error}</Alert>
      <div className="card table-card">
        <table>
          <thead><tr><th>When</th><th>Administrator</th><th>Action</th><th>Details</th></tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.id}>
                <td className="nowrap">{fmt(r.createdAt)}</td>
                <td>{r.actorName}</td>
                <td><span className={`badge badge-a-${ACTIONS[r.action]?.[1] ?? 'off'}`}>{ACTIONS[r.action]?.[0] ?? r.action}</span></td>
                <td className="details">{r.details}</td>
              </tr>
            ))}
            {!loading && rows.length === 0 && <tr><td colSpan="4" className="empty-cell">No recorded action yet. Approve a hospital or block a user and it will appear here.</td></tr>}
          </tbody>
        </table>
      </div>
      <Pagination data={data} onPage={setPage} />
    </>
  )
}
