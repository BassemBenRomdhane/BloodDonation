import { useCallback, useEffect, useState } from 'react'
import { api, download } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alert, Badge, ROLE_LABEL } from '../components/ui.jsx'
import Pagination from '../components/Pagination.jsx'

export default function AdminUsers() {
  const { user: me } = useAuth()
  const [q, setQ] = useState('')
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [busyId, setBusyId] = useState(null)
  const [exporting, setExporting] = useState(false)

  const load = useCallback(async (query, p) => {
    try { setData(await api(`/admin/users?q=${encodeURIComponent(query)}&page=${p}&size=10`)); setError('') }
    catch (e) { setError(e.message) } finally { setLoading(false) }
  }, [])

  // debounce the search box; changing the text goes back to the first page
  useEffect(() => { const t = setTimeout(() => load(q, page), 250); return () => clearTimeout(t) }, [q, page, load])

  async function toggle(u) {
    setBusyId(u.id); setError('')
    try {
      const updated = await api(`/admin/users/${u.id}/status`, { method: 'PATCH', body: { status: u.status === 'ACTIVE' ? 'BLOCKED' : 'ACTIVE' } })
      setData((d) => ({ ...d, content: d.content.map((x) => (x.id === updated.id ? updated : x)) }))
    } catch (e) { setError(e.message) } finally { setBusyId(null) }
  }

  async function exportCsv() {
    setExporting(true); setError('')
    try { await download(`/admin/users/export?q=${encodeURIComponent(q)}`, 'users.csv') }
    catch (e) { setError(e.message) } finally { setExporting(false) }
  }

  const users = data?.content ?? []
  return (
    <>
      <div className="page-head">
        <div>
          <h1>Users</h1>
          <p className="muted">Search accounts and block or unblock them.</p>
        </div>
        <button className="btn btn-outline" onClick={exportCsv} disabled={exporting}>{exporting ? 'Exporting…' : '⬇ Export CSV'}</button>
      </div>
      <div className="field">
        <label htmlFor="search">Search</label>
        <input id="search" placeholder="Name or email" value={q} onChange={(e) => { setQ(e.target.value); setPage(0) }} autoFocus />
      </div>
      <Alert>{error}</Alert>
      <div className="card table-card">
        <table>
          <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th /></tr></thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id}>
                <td><span className="cell-user"><span className="avatar sm" aria-hidden="true">{u.fullName.split(' ').slice(0, 2).map((w) => w[0]).join('').toUpperCase()}</span>{u.fullName}</span></td>
                <td>{u.email}</td>
                <td>{ROLE_LABEL[u.role]}</td>
                <td><Badge status={u.status} /></td>
                <td className="right">
                  {u.id === me.userId ? <span className="muted small">You</span> : (
                    <button className={`btn ${u.status === 'BLOCKED' ? 'btn-primary' : 'btn-outline'} btn-sm`}
                            disabled={busyId === u.id} onClick={() => toggle(u)}>
                      {u.status === 'BLOCKED' ? 'Unblock' : 'Block'}
                    </button>
                  )}
                </td>
              </tr>
            ))}
            {!loading && users.length === 0 && <tr><td colSpan="5" className="empty-cell">No user matches “{q}”.</td></tr>}
          </tbody>
        </table>
      </div>
      <Pagination data={data} onPage={setPage} />
    </>
  )
}
