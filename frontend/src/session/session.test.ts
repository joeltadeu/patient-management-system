import { expect, test } from 'vitest'
import { PATIENT, token } from '../test/helpers'
import { readSession, sessionFromToken, storeSession } from './session'

test('reads the owner and role from the token', () => {
  const jwt = token({ sub: '9', roles: ['ROLE_PATIENT'], domainId: 7 })
  expect(sessionFromToken('ann@pms.ie', { accessToken: jwt, refreshToken: 'r' })).toEqual({
    email: 'ann@pms.ie',
    token: jwt,
    refreshToken: 'r',
    role: 'ROLE_PATIENT',
    domainId: 7,
  })
})

test('an administrator has no doctor or patient number', () => {
  const jwt = token({ roles: ['ROLE_HEALTHCARE_ADMIN'], domainId: null })
  expect(sessionFromToken('a@pms.ie', { accessToken: jwt, refreshToken: 'r' }).domainId).toBeUndefined()
})

test('keeps a session until it is removed', () => {
  storeSession(PATIENT)
  expect(readSession()).toEqual(PATIENT)
  storeSession(null)
  expect(readSession()).toBeNull()
})
