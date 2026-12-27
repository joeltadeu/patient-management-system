import { screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import { ADMIN, mockApi, openApp } from '../test/helpers'

test('adds an administrator, who has no doctor or patient number', async () => {
  const { last } = mockApi({
    'POST /v1/users': { status: 201, body: { id: 4, email: 'new@pms.ie', role: 'ROLE_HEALTHCARE_ADMIN' } },
  })
  const user = openApp('/logins', ADMIN)
  expect(screen.queryByLabelText('Patient number')).toBeNull()
  await user.type(screen.getByLabelText('Email'), 'new@pms.ie')
  await user.type(screen.getByLabelText(/^Password/), 'Admin@1234!')
  await user.click(screen.getByRole('button', { name: 'Add login' }))
  expect(await screen.findByText('new@pms.ie can log in now.')).toBeDefined()
  expect(last('POST')?.body).toEqual({ email: 'new@pms.ie', password: 'Admin@1234!', role: 'ROLE_HEALTHCARE_ADMIN' })
})

test('links the login of a patient to the patient', async () => {
  const { last } = mockApi({ 'POST /v1/users': { status: 400, body: { description: 'An account already exists' } } })
  const user = openApp('/logins', ADMIN)
  await user.selectOptions(screen.getByLabelText('Role'), 'Patient')
  await user.type(screen.getByLabelText('Patient number'), '7')
  await user.type(screen.getByLabelText('Email'), 'john@pms.ie')
  await user.type(screen.getByLabelText(/^Password/), 'Patient@1234!')
  await user.click(screen.getByRole('button', { name: 'Add login' }))
  expect(await screen.findByText('An account already exists')).toBeDefined()
  expect(last('POST')?.body).toMatchObject({ role: 'ROLE_PATIENT', domainId: 7 })
})

test('disables a login', async () => {
  const { last } = mockApi({ 'DELETE /v1/users/domain/3': { status: 200 } })
  const user = openApp('/logins', ADMIN)
  await user.selectOptions(screen.getByLabelText('Whose login?'), 'Doctor')
  await user.type(screen.getByLabelText('Doctor or patient number'), '3')
  await user.click(screen.getByRole('button', { name: 'Disable login' }))
  expect(await screen.findByText('If that login exists, it can no longer be used.')).toBeDefined()
  expect(last('DELETE')?.url).toBe('/api/v1/users/domain/3?role=ROLE_DOCTOR')
})
