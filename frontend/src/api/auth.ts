import { sessionFromToken } from '../session/session'
import type { Role } from '../session/session'
import { api, query } from './client'
import type { Login, LoginInput } from './types'

export async function login(email: string, password: string) {
  const { accessToken } = await api<{ accessToken: string }>('/v1/auth/login', {
    method: 'POST',
    body: { email, password },
  })
  return sessionFromToken(email, accessToken)
}

export const createLogin = (body: LoginInput) => api<Login>('/v1/users', { method: 'POST', body })

export const disableLogin = (domainId: number, role: Role) =>
  api<void>(`/v1/users/domain/${domainId}?${query({ role })}`, { method: 'DELETE' })
