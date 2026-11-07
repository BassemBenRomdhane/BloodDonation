import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth.jsx'
import { ROLE_LABEL } from './ui.jsx'

const initials = (name = '') => name.split(' ').filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('')

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const links =
    user?.role === 'ADMIN' ? [['/admin/hospitals', 'Hospitals'], ['/admin/requests', 'Blood requests'], ['/admin/users', 'Users'], ['/admin/audit', 'Audit log']]
    : user?.role === 'HOSPITAL_STAFF' ? [['/hospital', 'My hospital'], ['/hospital/requests', 'Blood requests']]
    : []

  return (
    <div className="app">
      <header className="topbar">
        <div className="container topbar-inner">
          <Link to="/" className="brand" aria-label="Don du Sang Tunisie">
            <img src="/logo-mark.png" alt="" />
            <span className="brand-text"><b>Don du Sang</b><small>Tunisie · Coordination</small></span>
          </Link>
          <nav className="nav">
            {links.map(([to, label]) => (
              <NavLink key={to} to={to} end className={({ isActive }) => (isActive ? 'active' : '')}>{label}</NavLink>
            ))}
          </nav>
          {user && (
            <div className="usermenu">
              <Link to="/account" className="who-link" title="My account">
                <div className="avatar" aria-hidden="true">{initials(user.fullName)}</div>
                <div className="who"><b>{user.fullName}</b><small>{ROLE_LABEL[user.role]}</small></div>
              </Link>
              <button className="btn btn-outline btn-sm" onClick={() => { logout(); navigate('/login') }}>Log out</button>
            </div>
          )}
        </div>
      </header>
      <main className="container page"><Outlet /></main>
      <footer className="footer">Don du Sang Tunisie · Blood Donation Coordination Platform</footer>
    </div>
  )
}
