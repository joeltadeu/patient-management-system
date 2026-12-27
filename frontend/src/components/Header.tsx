import { Link, NavLink, useNavigate } from 'react-router'
import type { Role } from '../session/session'
import { useSession } from '../session/SessionProvider'

const LINKS: Record<Role, { to: string; label: string }[]> = {
  ROLE_HEALTHCARE_ADMIN: [
    { to: '/appointments', label: 'Appointments' },
    { to: '/patients', label: 'Patients' },
    { to: '/doctors', label: 'Doctors' },
    { to: '/logins', label: 'Logins' },
  ],
  ROLE_DOCTOR: [{ to: '/profile', label: 'My details' }],
  ROLE_PATIENT: [
    { to: '/appointments', label: 'My appointments' },
    { to: '/profile', label: 'My details' },
  ],
}

export function Header() {
  const { session, setSession } = useSession()
  const navigate = useNavigate()

  function logOut() {
    setSession(null)
    navigate('/login')
  }

  return (
    <header className="top">
      <div className="top-inner">
        <Link to="/" className="brand">
          <img src="/icon.svg" alt="" width="28" height="28" />
          Patient Management
        </Link>
        {session && (
          <nav>
            {LINKS[session.role].map(({ to, label }) => (
              <NavLink key={to} to={to}>
                {label}
              </NavLink>
            ))}
            <span className="who">{session.email}</span>
            <button type="button" className="link" onClick={logOut}>
              Log out
            </button>
          </nav>
        )}
      </div>
    </header>
  )
}
