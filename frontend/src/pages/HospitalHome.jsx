import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api.js'
import { Alert, Badge, Field } from '../components/ui.jsx'

const EMPTY = { name: '', address: '', latitude: '', longitude: '', phone: '' }

export default function HospitalHome() {
  const [hospital, setHospital] = useState(null)
  const [loading, setLoading] = useState(true)
  const [editing, setEditing] = useState(false)
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState('')
  const [fields, setFields] = useState({})
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    api('/hospitals/mine').then(setHospital).catch((e) => { if (e.status !== 404) setError(e.message) }).finally(() => setLoading(false))
  }, [])

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    setError(''); setFields({}); setBusy(true)
    const lat = parseFloat(form.latitude), lon = parseFloat(form.longitude)
    const body = { ...form, latitude: Number.isNaN(lat) ? null : lat, longitude: Number.isNaN(lon) ? null : lon }
    try {
      const h = await api(hospital ? '/hospitals/mine' : '/hospitals', { method: hospital ? 'PUT' : 'POST', body })
      setHospital(h); setEditing(false)
    } catch (err) { setError(err.message); setFields(err.fields || {}) } finally { setBusy(false) }
  }

  function startEdit() {
    setForm({ name: hospital.name, address: hospital.address, latitude: hospital.latitude, longitude: hospital.longitude, phone: hospital.phone })
    setEditing(true)
  }

  if (loading) return <p className="muted">Loading…</p>

  if (hospital && !editing) {
    return (
      <>
        <h1>My hospital</h1>
        <p className="muted">Your hospital must be verified by an administrator before you can publish blood requests.</p>
        <Alert>{error}</Alert>
        {hospital.status === 'PENDING' && <Alert kind="info">Your hospital is waiting for the administrator’s decision.</Alert>}
        {hospital.status === 'VERIFIED' && <Alert kind="success">Your hospital is verified. You can publish blood requests.</Alert>}
        {hospital.status === 'REJECTED' && <Alert>Your hospital was rejected. Correct the details and resubmit it for review.</Alert>}
        <div className="card detail">
          <h2>{hospital.name}</h2>
          <dl>
            <dt>Address</dt><dd>{hospital.address}</dd>
            <dt>GPS</dt><dd>{hospital.latitude}, {hospital.longitude}</dd>
            <dt>Phone</dt><dd>{hospital.phone}</dd>
            <dt>Status</dt><dd><Badge status={hospital.status} /></dd>
          </dl>
          {hospital.status === 'VERIFIED' && <div className="actions"><Link className="btn btn-primary" to="/hospital/requests">Publish a blood request</Link></div>}
          {hospital.status === 'REJECTED' && <div className="actions"><button className="btn btn-primary" onClick={startEdit}>Edit and resubmit</button></div>}
        </div>
      </>
    )
  }

  return (
    <>
      <h1>{hospital ? 'Resubmit your hospital' : 'Register your hospital'}</h1>
      <p className="muted">An administrator will review it before you can publish blood requests.</p>
      <Alert>{error}</Alert>
      <form className="card" onSubmit={submit} noValidate>
        <Field label="Hospital name" htmlFor="name" error={fields.name}><input id="name" value={form.name} onChange={set('name')} /></Field>
        <Field label="Address" htmlFor="address" error={fields.address}><input id="address" value={form.address} onChange={set('address')} /></Field>
        <div className="row2">
          <Field label="Latitude" htmlFor="lat" error={fields.latitude}><input id="lat" inputMode="decimal" value={form.latitude} onChange={set('latitude')} placeholder="36.8028" /></Field>
          <Field label="Longitude" htmlFor="lon" error={fields.longitude}><input id="lon" inputMode="decimal" value={form.longitude} onChange={set('longitude')} placeholder="10.1658" /></Field>
        </div>
        <Field label="Phone" htmlFor="phone" error={fields.phone}><input id="phone" value={form.phone} onChange={set('phone')} /></Field>
        <div className="actions">
          <button className="btn btn-primary" disabled={busy}>{busy ? 'Sending…' : hospital ? 'Resubmit' : 'Register hospital'}</button>
          {hospital && <button type="button" className="btn btn-outline" onClick={() => setEditing(false)}>Cancel</button>}
        </div>
      </form>
    </>
  )
}
