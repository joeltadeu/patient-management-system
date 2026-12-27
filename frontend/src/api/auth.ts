import { sessionFromToken } from '../session/session'
import type { Role } from '../session/session'
import { api, query } from './client'
import type { Login, LoginInput, Tokens } from './types'

export async function login(email: string, password: string) {
  const tokens = await api<Tokens>('/v1/auth/login', {
    method: 'POST',
    body: { email, password },
  })
  return sessionFromToken(email, tokens)
}

export const logout = (refreshToken: string) =>
  api<void>('/v1/auth/logout', { method: 'POST', body: { refreshToken } })

export const createLogin = (body: LoginInput) => api<Login>('/v1/users', { method: 'POST', body })

export const disableLogin = (domainId: number, role: Role) =>
  api<void>(`/v1/users/domain/${domainId}?${query({ role })}`, { method: 'DELETE' })
