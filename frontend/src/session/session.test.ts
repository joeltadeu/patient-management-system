import { expect, test } from 'vitest'
import { PATIENT, session, token } from '../test/helpers'
import { readSession, sessionFromToken, storeSession } from './session'

test('reads the owner, role and end from the token', () => {
  const jwt = token({ sub: '9', roles: ['ROLE_PATIENT'], domainId: 7, exp: 1000 })
  expect(sessionFromToken('ann@pms.ie', jwt)).toEqual({
    email: 'ann@pms.ie',
    token: jwt,
    role: 'ROLE_PATIENT',
    domainId: 7,
    expiresAt: 1_000_000,
  })
})

test('an administrator has no doctor or patient number', () => {
  const jwt = token({ roles: ['ROLE_HEALTHCARE_ADMIN'], domainId: null, exp: 1 })
  expect(sessionFromToken('a@pms.ie', jwt).domainId).toBeUndefined()
})

test('keeps a session until it ends', () => {
  storeSession(PATIENT)
  expect(readSession()).toEqual(PATIENT)
  storeSession(session('ROLE_PATIENT', 7, Date.now() - 1))
  expect(readSession()).toBeNull()
  storeSession(null)
  expect(readSession()).toBeNull()
})
