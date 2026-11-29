export const STATUS_LABEL: Record<string, string> = {
  PENDING: 'Pending', VERIFIED: 'Verified', REJECTED: 'Rejected',
  ACTIVE: 'Active', BLOCKED: 'Blocked',
  OPEN: 'Open', FULFILLED: 'Fulfilled', CANCELLED: 'Cancelled', EXPIRED: 'Expired',
};
export const ROLE_LABEL: Record<string, string> = { ADMIN: 'Administrator', HOSPITAL_STAFF: 'Hospital staff', DONOR: 'Donor' };

export const BLOOD_GROUPS: [string, string][] = [['A_POS', 'A+'], ['A_NEG', 'A-'], ['B_POS', 'B+'], ['B_NEG', 'B-'], ['AB_POS', 'AB+'], ['AB_NEG', 'AB-'], ['O_POS', 'O+'], ['O_NEG', 'O-']];
export const URGENCIES: [string, string][] = [['NORMAL', 'Normal'], ['URGENT', 'Urgent'], ['CRITICAL', 'Critical']];

export const fmtDate = (d: string) =>
  new Date(d.length === 10 ? d + 'T00:00:00' : d).toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' });

export const fmtDateTime = (d: string) =>
  new Date(d).toLocaleString('en-GB', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });

export const todayISO = () => {
  const d = new Date();
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
};

export const initials = (name = '') => name.split(' ').filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('');
