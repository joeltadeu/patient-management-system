import { expect, test, vi } from 'vitest'
import { readSession, storeSession } from '../session/session'
import { ADMIN, mockApi, token } from '../test/helpers'
import { api, errorMessage, onUnauthorized, query } from './client'

test('sends the token and JSON, and reads an empty answer', async () => {
  storeSession(ADMIN)
  const fetch = vi.fn().mockResolvedValue(new Response(''))
  vi.stubGlobal('fetch', fetch)

  expect(await api('/v1/doctors/1', { method: 'PUT', body: { phone: '1' } })).toBeUndefined()

  const [url, options] = fetch.mock.calls[0]
  expect(url).toBe('/api/v1/doctors/1')
  expect(options.body).toBe('{"phone":"1"}')
  expect(options.headers.get('Authorization')).toBe('Bearer abc')
})

test('tells when the token is no longer accepted, until nobody listens', async () => {
  const listener = vi.fn()
  const stop = onUnauthorized(listener)
  mockApi({ 'GET /v1/doctors': { status: 401 } })

  await expect(api('/v1/doctors')).rejects.toThrow('Your session has ended')
  stop()
  await expect(api('/v1/doctors')).rejects.toMatchObject({ status: 401 })

  expect(listener).toHaveBeenCalledOnce()
})

test('renews the session once for requests that fail together, and repeats them', async () => {
  storeSession(ADMIN)
  const fresh = token({ roles: ['ROLE_HEALTHCARE_ADMIN'], domainId: null })
  let renewals = 0
  vi.stubGlobal('fetch', async (url: string, { headers, body }: { headers: Headers; body?: string }) => {
    if (url === '/api/v1/auth/refresh') {
      renewals++
      expect(body).toBe('{"refreshToken":"refresh"}')
      return new Response(JSON.stringify({ accessToken: fresh, refreshToken: 'next' }))
    }
    const isFresh = headers.get('Authorization') === `Bearer ${fresh}`
    return new Response(isFresh ? '"data"' : '', { status: isFresh ? 200 : 401 })
  })

  expect(await Promise.all([api('/v1/doctors'), api('/v1/patients')])).toEqual(['data', 'data'])

  expect(renewals).toBe(1)
  expect(readSession()).toMatchObject({ email: ADMIN.email, token: fresh, refreshToken: 'next' })
})

test('keeps the session when it cannot be renewed because the server is down', async () => {
  storeSession(ADMIN)
  const listener = vi.fn()
  onUnauthorized(listener)
  mockApi({ 'GET /v1/doctors': { status: 401 }, 'POST /v1/auth/refresh': { status: 503 } })

  await expect(api('/v1/doctors')).rejects.toMatchObject({ status: 503 })

  expect(listener).not.toHaveBeenCalled()
  expect(readSession()).toEqual(ADMIN)
})

test('does not log in again someone who logged out while the session was renewed', async () => {
  storeSession(ADMIN)
  vi.stubGlobal('fetch', async (url: string) => {
    if (!url.endsWith('/refresh')) return new Response('', { status: 401 })
    storeSession(null)
    return new Response(JSON.stringify({ accessToken: token({ roles: ['ROLE_PATIENT'] }), refreshToken: 'next' }))
  })

  await expect(api('/v1/doctors')).rejects.toMatchObject({ status: 401 })

  expect(readSession()).toBeNull()
})

test('says that the server cannot be reached', async () => {
  vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError()))
  await expect(api('/v1/doctors')).rejects.toThrow('cannot be reached')
})

test.each([
  [400, '{"attributes":[{"attribute":"email","errors":["Invalid email"]}]}', 'Invalid email'],
  [409, '{"description":"Appointment cannot be updated"}', 'Appointment cannot be updated'],
  [403, '{"description":"Access Denied"}', 'Your account is not allowed to do this.'],
  [502, '<html>', 'Something went wrong (502). Try again in a moment.'],
  [500, '{}', 'Something went wrong (500). Try again in a moment.'],
])('turns error %i into a message', (status, body, message) => {
  expect(errorMessage(status, body)).toBe(message)
})

test('leaves empty filters out of the address', () => {
  expect(query({ firstName: 'Zoë', email: '', doctorId: null, pageNumber: 0 })).toBe('firstName=Zo%C3%AB&pageNumber=0')
})
