import { readSession } from '../session/session'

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

/** Calls the gateway with the token of the session. */
export async function api<T>(path: string, options: { method?: string; body?: unknown } = {}): Promise<T> {
  const { method = 'GET', body } = options
  const headers = new Headers()
  const session = readSession()
  if (session) headers.set('Authorization', `Bearer ${session.token}`)
  if (body !== undefined) headers.set('Content-Type', 'application/json')

  let response: Response
  try {
    response = await fetch(`/api${path}`, { method, headers, body: JSON.stringify(body) })
  } catch {
    throw new ApiError(0, 'The server cannot be reached. Check that the application is running.')
  }
  const text = await response.text()
  if (response.status === 401) unauthorized()
  if (!response.ok) throw new ApiError(response.status, errorMessage(response.status, text))
  return (text ? JSON.parse(text) : undefined) as T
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
