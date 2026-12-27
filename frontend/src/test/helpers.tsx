import { render } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { vi } from 'vitest'
import { App } from '../App'
import type { Appointment, Doctor, Page, Patient } from '../api/types'
import { storeSession } from '../session/session'
import type { Role, Session } from '../session/session'
import { SessionProvider } from '../session/SessionProvider'

export const session = (role: Role, domainId?: number): Session => ({
  email: 'ann@pms.ie',
  token: 'abc',
  refreshToken: 'refresh',
  role,
  domainId,
})
export const ADMIN = session('ROLE_HEALTHCARE_ADMIN')
export const PATIENT = session('ROLE_PATIENT', 7)
export const DOCTOR = session('ROLE_DOCTOR', 3)

/** A token as the auth service signs it, with a signature nobody checks here. */
export const token = (claims: object) => `head.${btoa(JSON.stringify(claims))}.signature`

export const doctor: Doctor = {
  id: 3,
  firstName: 'Mary',
  lastName: 'Byrne',
  title: 'Dr.',
  speciality: 'Cardiology',
  email: 'mary@pms.ie',
  phone: '01 555 0100',
  department: 'Heart',
}
export const patient: Patient = {
  id: 7,
  firstName: 'John',
  lastName: 'Doe',
  email: 'john@pms.ie',
  address: '1 Main Street',
  dateOfBirth: '1980-01-31',
}
export const appointment: Appointment = {
  id: 20,
  patient,
  doctor,
  startTime: '2099-05-04T10:30:00',
  endTime: '2099-05-04T11:30:00',
  duration: 60,
  title: 'Knee pain',
  description: 'After running',
  type: 'FOLLOW_UP',
  status: 'SCHEDULED',
}

export const page = <T,>(content: T[], totalPages = 1): Page<T> => ({
  content,
  totalPages,
  totalElements: content.length,
})

type Answer = unknown | { status: number; body?: unknown }

/** What many pages ask for besides their own data. */
const COMMON: Record<string, Answer> = {
  'GET /v1/doctors/names': page([doctor]),
  'GET /v1/specialities': [
    { id: 5, name: 'Cardiology' },
    { id: 14, name: 'Neurology' },
  ],
  'GET /v1/doctors/3/login': { status: 'UP_TO_DATE' },
  'GET /v1/patients/7/login': { status: 'UP_TO_DATE' },
  'POST /v1/auth/logout': undefined,
}

/** Answers the calls named "METHOD /path", without the query, and fails on any other call. */
export function mockApi(own: Record<string, Answer>) {
  const answers = () => ({ ...COMMON, ...own })
  const calls: { method: string; url: string; body?: unknown }[] = []
  vi.stubGlobal('fetch', async (url: string, { method, body }: { method: string; body?: string }) => {
    calls.push({ method, url, body: body && JSON.parse(body) })
    const name = `${method} ${url.replace(/^\/api/, '').split('?')[0]}`
    if (!(name in answers())) throw new Error(`Unexpected call: ${name}`)
    const answer = answers()[name] as { status?: unknown; body?: unknown } | undefined
    // an appointment also has a status, but it is not a number
    if (typeof answer?.status === 'number') {
      return new Response(answer.body ? JSON.stringify(answer.body) : '', { status: answer.status })
    }
    return new Response(answer === undefined ? '' : JSON.stringify(answer))
  })
  return {
    calls,
    last: (method: string) => calls.findLast((call) => call.method === method),
  }
}

/** Opens the whole application at an address. */
export function openApp(path: string, as: Session | null) {
  storeSession(as)
  render(
    <MemoryRouter initialEntries={[path]}>
      <SessionProvider>
        <App />
      </SessionProvider>
    </MemoryRouter>,
  )
  return userEvent.setup()
}
