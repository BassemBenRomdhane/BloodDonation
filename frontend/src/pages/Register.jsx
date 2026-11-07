import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api.js'
import { Alert, Field } from '../components/ui.jsx'
import AuthShell from '../components/AuthShell.jsx'

export default function Register() {
  const navigate = useNavigate()
  const [form, setForm] = useState({ role: 'HOSPITAL_STAFF', fullName: '', email: '', phone: '', password: '', consentGiven: false })
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

  async function submit(e) {
    e.preventDefault()
    setError(''); setFields({}); setBusy(true)
    try {
      await api('/auth/register', { method: 'POST', body: { ...form, phone: form.phone.trim() || null } })
      navigate('/login', { replace: true })
    } catch (err) {
      setError(err.message); setFields(err.fields || {})
    } finally { setBusy(false) }
  }

  return (
    <AuthShell>
      <h1>Hospital staff sign-up</h1>
      <p className="muted">Create your account, then register your hospital. An administrator verifies it before you can publish blood requests.</p>
      <Alert>{error}</Alert>
      <form className="card" onSubmit={submit} noValidate>
        <Field label="Full name" htmlFor="fullName" error={fields.fullName}>
          <input id="fullName" value={form.fullName} onChange={set('fullName')} />
        </Field>
        <Field label="Email" htmlFor="email" error={fields.email}>
          <input id="email" type="email" value={form.email} onChange={set('email')} />
        </Field>
        <Field label="Phone" htmlFor="phone" error={fields.phone}>
          <input id="phone" value={form.phone} onChange={set('phone')} placeholder="+216 20 000 000" />
        </Field>
        <Field label="Password (min. 8 characters)" htmlFor="password" error={fields.password}>
          <input id="password" type="password" value={form.password} onChange={set('password')} autoComplete="new-password" />
        </Field>
        <label className="check">
          <input type="checkbox" checked={form.consentGiven} onChange={set('consentGiven')} />
          I consent to the collection of my personal data.
        </label>
        {fields.consentGiven && <div className="field-error">{fields.consentGiven}</div>}
        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? 'Creating…' : 'Create account'}</button>
        <p className="muted small">Already registered? <Link to="/login">Log in</Link></p>
      </form>
    </AuthShell>
  )
}
