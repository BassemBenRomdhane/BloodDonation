export const STATUS_LABEL = {
  PENDING: 'Pending', VERIFIED: 'Verified', REJECTED: 'Rejected',
  ACTIVE: 'Active', BLOCKED: 'Blocked',
  OPEN: 'Open', FULFILLED: 'Fulfilled', CANCELLED: 'Cancelled', EXPIRED: 'Expired',
}
export const ROLE_LABEL = { ADMIN: 'Administrator', HOSPITAL_STAFF: 'Hospital staff', DONOR: 'Donor' }

export function Badge({ status }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{STATUS_LABEL[status] ?? status}</span>
}

export function Alert({ kind = 'error', children }) {
  if (!children) return null
  return <div className={`alert alert-${kind}`} role={kind === 'error' ? 'alert' : 'status'}>{children}</div>
}

export function Field({ label, error, children, htmlFor }) {
  return (
    <div className="field">
      <label htmlFor={htmlFor}>{label}</label>
      {children}
      {error && <div className="field-error">{error}</div>}
    </div>
  )
}

export const BLOOD_GROUPS = [['A_POS', 'A+'], ['A_NEG', 'A-'], ['B_POS', 'B+'], ['B_NEG', 'B-'], ['AB_POS', 'AB+'], ['AB_NEG', 'AB-'], ['O_POS', 'O+'], ['O_NEG', 'O-']]
export const URGENCIES = [['NORMAL', 'Normal'], ['URGENT', 'Urgent'], ['CRITICAL', 'Critical']]

export function UrgencyBadge({ urgency }) {
  return <span className={`badge badge-u-${urgency.toLowerCase()}`}>{URGENCIES.find(([v]) => v === urgency)?.[1] ?? urgency}</span>
}

/** Open-but-past-deadline requests are shown as Expired. */
export function RequestStatusBadge({ request }) {
  return <Badge status={request.expired ? 'EXPIRED' : request.status} />
}

export const fmtDate = (d) => new Date(d.length === 10 ? d + 'T00:00:00' : d).toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' })
export const todayISO = () => { const d = new Date(); return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10) }
