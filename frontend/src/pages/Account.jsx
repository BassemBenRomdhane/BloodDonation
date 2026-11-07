import { useEffect, useState } from 'react'
import { api } from '../api.js'
import { useAuth } from '../auth.jsx'
import { Alert, Field, ROLE_LABEL } from '../components/ui.jsx'

export default function Account() {
  const { user, updateSession } = useAuth()
  const [form, setForm] = useState(null)
  const [pwd, setPwd] = useState({ currentPassword: '', newPassword: '', confirm: '' })
  const [profileMsg, setProfileMsg] = useState({ kind: '', text: '' })
  const [pwdMsg, setPwdMsg] = useState({ kind: '', text: '' })
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState('')

  useEffect(() => {
    api('/account').then((a) => setForm({ fullName: a.fullName, phone: a.phone || '', email: a.email }))
      .catch((e) => setProfileMsg({ kind: 'error', text: e.message }))
  }, [])

  async function saveProfile(e) {
    e.preventDefault()
    setBusy('profile'); setProfileMsg({ kind: '', text: '' }); setFields({})
    try {
      const a = await api('/account', { method: 'PUT', body: { fullName: form.fullName, phone: form.phone.trim() || null } })
      updateSession({ fullName: a.fullName })
      setProfileMsg({ kind: 'success', text: 'Your details have been updated.' })
    } catch (err) { setFields(err.fields || {}); setProfileMsg({ kind: 'error', text: err.message }) } finally { setBusy('') }
  }

  async function changePassword(e) {
    e.preventDefault()
    setPwdMsg({ kind: '', text: '' }); setFields({})
    if (pwd.newPassword.length < 8) return setPwdMsg({ kind: 'error', text: 'The new password must be at least 8 characters.' })
    if (pwd.newPassword !== pwd.confirm) return setPwdMsg({ kind: 'error', text: 'The two new passwords do not match.' })
    setBusy('password')
    try {
      await api('/account/password', { method: 'PUT', body: { currentPassword: pwd.currentPassword, newPassword: pwd.newPassword } })
      setPwd({ currentPassword: '', newPassword: '', confirm: '' })
      setPwdMsg({ kind: 'success', text: 'Password changed.' })
    } catch (err) { setPwdMsg({ kind: 'error', text: err.message }) } finally { setBusy('') }
  }

  if (!form) return <Alert>{profileMsg.text}</Alert>
  const setP = (k) => (e) => setPwd({ ...pwd, [k]: e.target.value })
  return (
    <>
      <h1>My account</h1>
      <p className="muted">{ROLE_LABEL[user.role]} · {form.email}</p>
      <div className="two-col">
        <form className="card" onSubmit={saveProfile} noValidate>
          <h2>Personal details</h2>
          <Alert kind={profileMsg.kind || 'error'}>{profileMsg.text}</Alert>
          <Field label="Full name" htmlFor="fn" error={fields.fullName}><input id="fn" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} /></Field>
          <Field label="Email" htmlFor="em"><input id="em" value={form.email} disabled /></Field>
          <Field label="Phone" htmlFor="ph" error={fields.phone}><input id="ph" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="+216 20 000 000" /></Field>
          <button className="btn btn-primary" disabled={busy === 'profile'}>{busy === 'profile' ? 'Saving…' : 'Save changes'}</button>
        </form>

        <form className="card" onSubmit={changePassword} noValidate>
          <h2>Change password</h2>
          <Alert kind={pwdMsg.kind || 'error'}>{pwdMsg.text}</Alert>
          <Field label="Current password" htmlFor="cp"><input id="cp" type="password" autoComplete="current-password" value={pwd.currentPassword} onChange={setP('currentPassword')} /></Field>
          <Field label="New password (min. 8 characters)" htmlFor="np"><input id="np" type="password" autoComplete="new-password" value={pwd.newPassword} onChange={setP('newPassword')} /></Field>
          <Field label="Confirm new password" htmlFor="cf"><input id="cf" type="password" autoComplete="new-password" value={pwd.confirm} onChange={setP('confirm')} /></Field>
          <button className="btn btn-primary" disabled={busy === 'password' || !pwd.currentPassword}>{busy === 'password' ? 'Changing…' : 'Change password'}</button>
        </form>
      </div>
    </>
  )
}
