import { fireEvent, screen, within } from '@testing-library/react'
import { expect, test, vi } from 'vitest'
import { ADMIN, DOCTOR, PATIENT, appointment, mockApi, openApp, page } from '../test/helpers'

const OWN = '/v1/patients/7/appointments'

test('a patient sees their own appointments, without their own name', async () => {
  const { calls } = mockApi({ [`GET ${OWN}`]: page([appointment]) })
  openApp('/appointments', PATIENT)
  const link = await screen.findByRole('link', { name: 'Knee pain' })
  expect(link.getAttribute('href')).toBe('/patients/7/appointments/20')
  expect(screen.getByText('Follow-up with Dr. Mary Byrne')).toBeDefined()
  expect(calls.map(({ url }) => url)).toContain(`/api${OWN}?pageNumber=0&pageSize=10`)
})

test('an administrator filters everyone, and turns the page', async () => {
  const { calls } = mockApi({ 'GET /v1/appointments': page([appointment], 3) })
  const user = openApp('/appointments', ADMIN)
  expect(await screen.findByText('Follow-up with Dr. Mary Byrne for John Doe')).toBeDefined()
  await user.selectOptions(screen.getByLabelText('Status'), 'Cancelled')
  await user.click(screen.getByRole('button', { name: 'Search' }))
  await user.click(await screen.findByRole('button', { name: 'Next' }))
  await screen.findByText('Page 2 of 3')
  expect(calls.map(({ url }) => url)).toContain('/api/v1/appointments?status=CANCELLED&pageNumber=1&pageSize=10')
  await user.click(screen.getByRole('button', { name: 'Clear' }))
  await screen.findByText('Page 1 of 3')
  expect(screen.getByLabelText('Status')).toHaveProperty('value', '')
})

test('an administrator chooses a doctor to filter by', async () => {
  const { calls } = mockApi({ 'GET /v1/appointments': page([appointment]) })
  const user = openApp('/appointments', ADMIN)
  await user.selectOptions(await screen.findByLabelText('Doctor'), 'Dr. Mary Byrne, Cardiology')
  await user.click(screen.getByRole('button', { name: 'Search' }))
  expect(await screen.findByLabelText('Doctor')).toHaveProperty('value', '3')
  expect(calls.map(({ url }) => url)).toContain('/api/v1/appointments?doctorId=3&pageNumber=0&pageSize=10')
})

test('a doctor sees who comes, and can only look', async () => {
  const { calls } = mockApi({ 'GET /v1/doctors/3/appointments': page([appointment]) })
  openApp('/appointments', DOCTOR)
  expect(await screen.findByText('Follow-up for John Doe, 60 minutes')).toBeDefined()
  expect(screen.getByText('After running')).toBeDefined()
  expect(screen.queryByRole('link', { name: 'Knee pain' })).toBeNull()
  expect(screen.queryByRole('link', { name: 'Book an appointment' })).toBeNull()
  expect(screen.queryByLabelText('Doctor')).toBeNull()
  expect(calls).toHaveLength(1)
})

test('an administrator opens the appointments of one patient', async () => {
  mockApi({ [`GET ${OWN}`]: page([]) })
  openApp('/patients/7/appointments', ADMIN)
  expect(await screen.findByText('No appointments found.')).toBeDefined()
  expect(screen.getByRole('link', { name: 'Book an appointment' })).toBeDefined()
})

test('a patient chooses a doctor and books', async () => {
  const { last } = mockApi({
    [`POST ${OWN}`]: { status: 201, body: appointment },
    [`GET ${OWN}/20`]: appointment,
  })
  const user = openApp('/patients/7/appointments/new', PATIENT)
  await user.type(screen.getByLabelText('Title'), 'Knee pain')
  await user.selectOptions(await screen.findByLabelText('Doctor'), 'Dr. Mary Byrne, Cardiology')
  fireEvent.change(screen.getByLabelText('Date and time'), { target: { value: '2099-05-04T10:30' } })
  await user.selectOptions(screen.getByLabelText('Type'), 'Follow-up')
  await user.type(screen.getByLabelText('Description'), 'After running')
  await user.click(screen.getByRole('button', { name: 'Book' }))
  expect(await screen.findByText('The appointment is saved.')).toBeDefined()
  expect(last('POST')?.body).toEqual({
    title: 'Knee pain',
    doctorId: 3,
    startTime: '2099-05-04T10:30',
    type: 'FOLLOW_UP',
    description: 'After running',
  })
})

test('an administrator changes an appointment', async () => {
  const { last } = mockApi({
    [`GET ${OWN}/20`]: appointment,
    [`PUT ${OWN}/20`]: appointment,
  })
  const user = openApp('/patients/7/appointments/20', ADMIN)
  await user.click(await screen.findByRole('link', { name: 'Change' }))
  expect(await screen.findByLabelText('Doctor')).toHaveProperty('value', '3')
  const title = screen.getByLabelText('Title')
  await user.clear(title)
  await user.type(title, 'Both knees')
  await user.click(screen.getByRole('button', { name: 'Save' }))
  await screen.findByText('The appointment is saved.')
  expect(last('PUT')?.body).toMatchObject({ title: 'Both knees', doctorId: 3, startTime: '2099-05-04T10:30' })
})

test('a patient cancels with a reason, and cannot delete', async () => {
  const answers: Record<string, unknown> = { [`GET ${OWN}/20`]: appointment, [`POST ${OWN}/20/cancel`]: appointment }
  const { last } = mockApi(answers)
  const user = openApp('/patients/7/appointments/20', PATIENT)
  await user.click(await screen.findByRole('button', { name: 'Cancel appointment' }))
  expect(screen.queryByRole('button', { name: 'Delete' })).toBeNull()
  await user.type(screen.getByLabelText('Why is it cancelled?'), 'I feel better')
  answers[`GET ${OWN}/20`] = {
    ...appointment,
    status: 'CANCELLED',
    cancellationTime: '2099-05-01T09:00:00',
    cancellationReason: 'I feel better',
  }
  await user.click(screen.getByRole('button', { name: 'Confirm the cancellation' }))
  expect(await screen.findByText(/1 May 2099.*I feel better/)).toBeDefined()
  expect(screen.queryByRole('link', { name: 'Change' })).toBeNull()
  expect(last('POST')?.body).toEqual({ reason: 'I feel better' })
})

test('an administrator deletes an appointment', async () => {
  vi.stubGlobal('confirm', () => true)
  const { last } = mockApi({
    [`GET ${OWN}/20`]: appointment,
    [`DELETE ${OWN}/20`]: { status: 200 },
    'GET /v1/appointments': page([]),
  })
  const user = openApp('/patients/7/appointments/20', ADMIN)
  await user.click(await screen.findByRole('button', { name: 'Delete' }))
  const main = within(await screen.findByRole('main'))
  expect(await main.findByText('No appointments found.')).toBeDefined()
  expect(last('DELETE')?.url).toBe(`/api${OWN}/20`)
})
