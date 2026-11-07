import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth.jsx'

// Donors only use the mobile app; this page is what a donor sees if they log in on the web.
export default function MobileOnly() {
  const { logout } = useAuth()
  const navigate = useNavigate()
  return (
    <div className="narrow center">
      <img src="/logo.png" alt="Don du Sang Tunisie" className="mobile-logo" />
      <h1>Please use the mobile app</h1>
      <p className="muted">The web platform is for hospitals and administrators. Donors manage their profile and answer blood requests from the Don du Sang Tunisie mobile application.</p>
      <button className="btn btn-outline" onClick={() => { logout(); navigate('/login') }}>Log out</button>
    </div>
  )
}
