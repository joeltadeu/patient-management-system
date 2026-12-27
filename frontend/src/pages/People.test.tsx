import { fireEvent, screen } from '@testing-library/react'
import { expect, test, vi } from 'vitest'
import { ADMIN, DOCTOR, PATIENT, doctor, mockApi, openApp, page, patient } from '../test/helpers'

test('searches doctors by speciality', async () => {
  const { calls } = mockApi({ 'GET /v1/doctors': page([doctor]) })
  const user = openApp('/doctors', ADMIN)
  await user.type(screen.getByLabelText('Speciality'), 'cardio{Enter}')
  expect(await screen.findByRole('link', { name: 'Dr. Mary Byrne' })).toBeDefined()
  expect(calls.at(-1)?.url).toBe('/api/v1/doctors?speciality=cardio&pageNumber=0&pageSize=10')
})

test('adds a doctor with a login', async () => {
  const { last } = mockApi({ 'POST /v1/doctors': { status: 201, body: doctor }, 'GET /v1/doctors/3': doctor })
  const user = openApp('/doctors/new', ADMIN)
  await user.type(screen.getByLabelText('First name'), 'Mary')
  await user.type(screen.getByLabelText('Last name'), 'Byrne')
  await user.type(screen.getByLabelText('Email'), 'mary@pms.ie')
  await user.type(screen.getByLabelText(/^First password/), 'Doctor@1234!')
  await user.selectOptions(await screen.findByLabelText('Speciality'), 'Cardiology')
  await user.type(screen.getByLabelText('Department'), 'Heart')
  await user.type(screen.getByLabelText('Phone'), '01 555 0100')
  await user.click(screen.getByRole('button', { name: 'Add doctor' }))
  expect(await screen.findByText('The doctor is added.')).toBeDefined()
  expect(last('POST')?.body).toEqual({
    title: 'Dr.',
    firstName: 'Mary',
    lastName: 'Byrne',
    email: 'mary@pms.ie',
    initialPassword: 'Doctor@1234!',
    specialityId: 5,
    department: 'Heart',
    phone: '01 555 0100',
  })
})

test('a doctor changes their own phone, and cannot delete themselves', async () => {
  const { last } = mockApi({ 'GET /v1/doctors/3': doctor, 'PUT /v1/doctors/3': undefined })
  const user = openApp('/profile', DOCTOR)
  const phone = await screen.findByLabelText('Phone')
  expect(await screen.findByLabelText('Speciality')).toHaveProperty('value', '5')
  await user.clear(phone)
  await user.type(phone, '999')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(await screen.findByText('The details are saved.')).toBeDefined()
  expect(last('PUT')?.body).toMatchObject({ phone: '999', specialityId: 5 })
  expect(screen.queryByRole('button', { name: 'Delete doctor' })).toBeNull()
})

test('deletes a doctor', async () => {
  vi.stubGlobal('confirm', () => true)
  mockApi({ 'GET /v1/doctors/3': doctor, 'DELETE /v1/doctors/3': undefined, 'GET /v1/doctors': page([]) })
  const user = openApp('/doctors/3', ADMIN)
  await user.click(await screen.findByRole('button', { name: 'Delete doctor' }))
  expect(await screen.findByText('No doctors found.')).toBeDefined()
})

test('lists patients with a link to their appointments', async () => {
  mockApi({ 'GET /v1/patients': page([patient]) })
  openApp('/patients', ADMIN)
  expect(await screen.findByText('Born on 31 January 1980')).toBeDefined()
  const links = screen.getAllByRole('link', { name: 'Appointments' }).map((link) => link.getAttribute('href'))
  expect(links).toContain('/patients/7/appointments')
})

test('adds a patient with a login', async () => {
  const { last } = mockApi({ 'POST /v1/patients': { status: 201, body: patient }, 'GET /v1/patients/7': patient })
  const user = openApp('/patients/new', ADMIN)
  await user.type(screen.getByLabelText('First name'), 'John')
  await user.type(screen.getByLabelText('Last name'), 'Doe')
  await user.type(screen.getByLabelText('Email'), 'john@pms.ie')
  await user.type(screen.getByLabelText(/^First password/), 'Patient@1234!')
  fireEvent.change(screen.getByLabelText('Date of birth'), { target: { value: '1980-01-31' } })
  await user.type(screen.getByLabelText('Address'), '1 Main Street')
  await user.click(screen.getByRole('button', { name: 'Add patient' }))
  expect(await screen.findByText('The patient is added.')).toBeDefined()
  expect(last('POST')?.body).toMatchObject({ dateOfBirth: '1980-01-31', initialPassword: 'Patient@1234!' })
})

test('a patient changes their email, which is also their login', async () => {
  mockApi({ 'GET /v1/patients/7': patient, 'PUT /v1/patients/7': undefined })
  const user = openApp('/profile', PATIENT)
  const email = await screen.findByLabelText(/^Email/)
  await user.clear(email)
  await user.type(email, 'new@pms.ie')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  expect(await screen.findByText('The details are saved.')).toBeDefined()
  expect(screen.getByText('new@pms.ie')).toBeDefined()
})

test('a patient sees why their change was refused', async () => {
  mockApi({
    'GET /v1/patients/7': patient,
    'PUT /v1/patients/7': { status: 400, body: { attributes: [{ attribute: 'email', errors: ['Invalid email'] }] } },
  })
  const user = openApp('/profile', PATIENT)
  await user.click(await screen.findByRole('button', { name: 'Save' }))
  expect((await screen.findByRole('alert')).textContent).toBe('Invalid email')
  expect(screen.queryByText('The details are saved.')).toBeNull()
})

test('deletes a patient', async () => {
  vi.stubGlobal('confirm', () => true)
  mockApi({ 'GET /v1/patients/7': patient, 'DELETE /v1/patients/7': undefined, 'GET /v1/patients': page([]) })
  const user = openApp('/patients/7', ADMIN)
  await user.click(await screen.findByRole('button', { name: 'Delete patient' }))
  expect(await screen.findByText('No patients found.')).toBeDefined()
})

test.each([
  ['/doctors/3', '/v1/doctors/3', doctor],
  ['/patients/7', '/v1/patients/7', patient],
])('an administrator tries a failed login again on %s', async (address, path, person) => {
  const answers: Record<string, unknown> = {
    [`GET ${path}`]: person,
    [`GET ${path}/login`]: { status: 'FAILED', error: 'The email is taken' },
    [`POST ${path}/login/retry`]: { status: 202 },
  }
  const { last } = mockApi(answers)
  const user = openApp(address, ADMIN)
  expect(await screen.findByText(/The email is taken/)).toBeDefined()
  answers[`GET ${path}/login`] = { status: 'PENDING' }
  await user.click(screen.getByRole('button', { name: 'Try again' }))
  expect(await screen.findByText('The login is being updated…')).toBeDefined()
  expect(last('POST')?.url).toBe(`/api${path}/login/retry`)
})
