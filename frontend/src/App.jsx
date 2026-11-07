import { Navigate, Route, Routes } from 'react-router-dom'
import { homeFor, useAuth } from './auth.jsx'
import Layout from './components/Layout.jsx'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import AdminHospitals from './pages/AdminHospitals.jsx'
import AdminUsers from './pages/AdminUsers.jsx'
import HospitalHome from './pages/HospitalHome.jsx'
import HospitalRequests from './pages/HospitalRequests.jsx'
import AdminRequests from './pages/AdminRequests.jsx'
import MobileOnly from './pages/MobileOnly.jsx'
import AdminAudit from './pages/AdminAudit.jsx'
import Account from './pages/Account.jsx'

function Guard({ role, roles, children }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  if (!(roles ?? [role]).includes(user.role)) return <Navigate to={homeFor(user.role)} replace />
  return children
}

function Landing() {
  const { user } = useAuth()
  return <Navigate to={user ? homeFor(user.role) : '/login'} replace />
}

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route path="/" element={<Landing />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/admin/hospitals" element={<Guard role="ADMIN"><AdminHospitals /></Guard>} />
        <Route path="/admin/users" element={<Guard role="ADMIN"><AdminUsers /></Guard>} />
        <Route path="/admin/requests" element={<Guard role="ADMIN"><AdminRequests /></Guard>} />
        <Route path="/hospital" element={<Guard role="HOSPITAL_STAFF"><HospitalHome /></Guard>} />
        <Route path="/hospital/requests" element={<Guard role="HOSPITAL_STAFF"><HospitalRequests /></Guard>} />
        <Route path="/admin/audit" element={<Guard role="ADMIN"><AdminAudit /></Guard>} />
        <Route path="/account" element={<Guard roles={['ADMIN', 'HOSPITAL_STAFF']}><Account /></Guard>} />
        <Route path="/mobile" element={<Guard role="DONOR"><MobileOnly /></Guard>} />
        <Route path="*" element={<Landing />} />
      </Route>
    </Routes>
  )
}
