import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { homeFor, useAuth } from '../auth.jsx'
import { Alert, Field } from '../components/ui.jsx'
import AuthShell from '../components/AuthShell.jsx'

export default function Login() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  if (user) return <Navigate to={homeFor(user.role)} replace />

  async function submit(e) {
    e.preventDefault()
    setError(''); setBusy(true)
    try {
      const s = await login(email, password)
      navigate(homeFor(s.role), { replace: true })
    } catch (err) {
      setError(err.message)
    } finally { setBusy(false) }
  }

  return (
    <AuthShell>
      <h1>Log in</h1>
      <p className="muted">For hospital staff and administrators. Donors use the mobile app.</p>
      <Alert>{error}</Alert>
      <form className="card" onSubmit={submit}>
        <Field label="Email" htmlFor="email">
          <input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoComplete="username" />
        </Field>
        <Field label="Password" htmlFor="password">
          <input id="password" type="password" value={password} onChange={(e) => setPassword(e.target.value)} required autoComplete="current-password" />
        </Field>
        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? 'Logging in…' : 'Log in'}</button>
        <p className="muted small">New here? <Link to="/register">Create an account</Link></p>
      </form>
      <p className="muted small demo">
        Demo accounts: <code>admin@don.tn</code> / <code>Admin123</code>, <code>hospital@don.tn</code> / <code>Hospital123</code>.
      </p>
    </AuthShell>
  )
}
