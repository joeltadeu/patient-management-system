import { readSession, sessionFromToken, storeSession } from '../session/session'
import type { Tokens } from './types'

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message)
  }
}

let unauthorized = () => {}

/** Calls the listener when the server no longer accepts the token. Returns how to stop listening. */
export function onUnauthorized(listener: () => void) {
  unauthorized = listener
  return () => {
    unauthorized = () => {}
  }
}

type Request = { method?: string; body?: unknown }

/** Calls the gateway with the token of the session, and with a new one when that has ended. */
export async function api<T>(path: string, request: Request = {}): Promise<T> {
  let response = await send(path, request)
  if (response.status === 401 && (await renewSession())) response = await send(path, request)
  if (response.status === 401) unauthorized()
  return read<T>(response)
}

async function send(path: string, { method = 'GET', body }: Request) {
  const headers = new Headers()
  const session = readSession()
  if (session) headers.set('Authorization', `Bearer ${session.token}`)
  if (body !== undefined) headers.set('Content-Type', 'application/json')
  try {
    return await fetch(`/api${path}`, { method, headers, body: JSON.stringify(body) })
  } catch {
    throw new ApiError(0, 'The server cannot be reached. Check that the application is running.')
  }
}

async function read<T>(response: Response) {
  const text = await response.text()
  if (!response.ok) throw new ApiError(response.status, errorMessage(response.status, text))
  return (text ? JSON.parse(text) : undefined) as T
}

let renewal: Promise<boolean> | undefined

/** A refresh token works once, so requests that fail together share one renewal. */
function renewSession() {
  renewal ??= renew().finally(() => {
    renewal = undefined
  })
  return renewal
}

async function renew() {
  const refreshToken = readSession()?.refreshToken
  if (!refreshToken) return false
  const response = await send('/v1/auth/refresh', { method: 'POST', body: { refreshToken } })
  if (response.status === 401) return false
  const tokens = await read<Tokens>(response)
  const session = readSession()
  if (!session) return false // logged out in the meantime
  storeSession(sessionFromToken(session.email, tokens))
  return true
}

export function errorMessage(status: number, text: string): string {
  if (status === 403) return 'Your account is not allowed to do this.'
  try {
    const error = JSON.parse(text)
    const details = (error.attributes ?? []).flatMap((a: { errors: string[] }) => a.errors)
    if (details.length) return details.join('. ')
    if (error.description) return error.description
  } catch {
    // not JSON: the gateway or a proxy answered
  }
  if (status === 401) return 'Your session has ended. Log in again.'
  return `Something went wrong (${status}). Try again in a moment.`
}

/** Leaves out what is empty, so an unused filter is not sent. */
export function query(params: Record<string, unknown>): string {
  const used = Object.entries(params).filter(([, value]) => value != null && value !== '')
  return new URLSearchParams(used.map(([key, value]) => [key, String(value)])).toString()
}
