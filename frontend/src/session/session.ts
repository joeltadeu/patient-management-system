export type Role = 'ROLE_HEALTHCARE_ADMIN' | 'ROLE_DOCTOR' | 'ROLE_PATIENT'

/** Who is logged in. `domainId` is the doctor or patient the login belongs to; an administrator has none. */
export type Session = { email: string; token: string; role: Role; domainId?: number; expiresAt: number }

const KEY = 'session'

/** The token already says who its owner is. The server checks the signature, this only reads it. */
export function sessionFromToken(email: string, token: string): Session {
  const payload = token.split('.')[1].replaceAll('-', '+').replaceAll('_', '/')
  const claims = JSON.parse(atob(payload))
  return { email, token, role: claims.roles[0], domainId: claims.domainId ?? undefined, expiresAt: claims.exp * 1000 }
}

export function readSession(): Session | null {
  const session: Session | null = JSON.parse(sessionStorage.getItem(KEY) ?? 'null')
  return session && session.expiresAt > Date.now() ? session : null
}

export function storeSession(session: Session | null) {
  if (session) sessionStorage.setItem(KEY, JSON.stringify(session))
  else sessionStorage.removeItem(KEY)
}
