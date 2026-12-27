import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import type { Role } from './session'
import { useSession } from './SessionProvider'

/** Sends visitors to the login, and back here afterwards. The server makes the real check. */
export function Private({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const { session } = useSession()
  const { pathname, search } = useLocation()
  if (!session) return <Navigate to={`/login?next=${encodeURIComponent(pathname + search)}`} replace />
  if (!roles.includes(session.role)) {
    return (
      <main className="page narrow">
        <h1>Your account cannot open this page</h1>
        <p>You are logged in as {session.email}. Log out and use an account that can.</p>
      </main>
    )
  }
  return children
}
