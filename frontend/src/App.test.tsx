import { screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import { ADMIN, DOCTOR, PATIENT, appointment, doctor, mockApi, openApp, page, patient, token } from './test/helpers'

const answer = (role: string, domainId: number | null) => ({
  accessToken: token({ roles: [role], domainId, exp: Date.now() / 1000 + 900 }),
})

test('a visitor logs in and comes back to the page that was asked for', async () => {
  const { last } = mockApi({
    'POST /v1/auth/login': answer('ROLE_PATIENT', 7),
    'GET /v1/patients/7': patient,
  })
  const user = openApp('/profile', null)
  await user.type(screen.getByLabelText('Email'), 'john@pms.ie')
  await user.type(screen.getByLabelText('Password'), 'secret')
  await user.click(screen.getByRole('button', { name: 'Log in' }))
  expect(await screen.findByRole('heading', { name: 'John Doe' })).toBeDefined()
  expect(last('POST')?.body).toEqual({ email: 'john@pms.ie', password: 'secret' })
})

test('a login never leaves this site', async () => {
  mockApi({ 'POST /v1/auth/login': answer('ROLE_HEALTHCARE_ADMIN', null), 'GET /v1/appointments': page([]) })
  const user = openApp('/login?next=//evil.example', null)
  await user.type(screen.getByLabelText('Email'), 'admin@pms.ie')
  await user.type(screen.getByLabelText('Password'), 'secret{Enter}')
  expect(await screen.findByRole('heading', { name: 'Appointments' })).toBeDefined()
})

test('a wrong password is explained', async () => {
  mockApi({ 'POST /v1/auth/login': { status: 401, body: { description: 'Invalid credentials' } } })
  const user = openApp('/login', null)
  await user.type(screen.getByLabelText('Email'), 'a@pms.ie')
  await user.type(screen.getByLabelText('Password'), 'wrong{Enter}')
  expect((await screen.findByRole('alert')).textContent).toBe('Invalid credentials')
})

test('a doctor starts at their own details, and cannot open the pages of others', async () => {
  mockApi({ 'GET /v1/doctors/3': doctor })
  openApp('/', DOCTOR)
  expect(await screen.findByRole('heading', { name: 'Dr. Mary Byrne' })).toBeDefined()
  expect(screen.queryByRole('link', { name: 'Patients' })).toBeNull()
})

test.each(['/patients', '/doctors', '/logins'])('a patient cannot open %s', (path) => {
  openApp(path, PATIENT)
  expect(screen.getByRole('heading', { name: 'Your account cannot open this page' })).toBeDefined()
})

test('goes to the login when the server ends the session', async () => {
  mockApi({ 'GET /v1/patients/7/appointments': { status: 401 } })
  openApp('/', PATIENT)
  expect(await screen.findByRole('heading', { name: 'Log in' })).toBeDefined()
})

test('logs out', async () => {
  mockApi({ 'GET /v1/appointments': page([appointment]) })
  const user = openApp('/', ADMIN)
  await user.click(await screen.findByRole('button', { name: 'Log out' }))
  expect(await screen.findByRole('heading', { name: 'Log in' })).toBeDefined()
  expect(sessionStorage.length).toBe(0)
})

test('an unknown address says so', () => {
  openApp('/nowhere', ADMIN)
  expect(screen.getByRole('heading', { name: 'This page does not exist' })).toBeDefined()
})
