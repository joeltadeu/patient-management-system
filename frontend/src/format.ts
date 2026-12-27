import type { Appointment } from './api/types'

/** The server sends local times without a zone, and they are shown as they come. */
export const dateTime = (value: string) =>
  new Intl.DateTimeFormat('en-GB', { dateStyle: 'full', timeStyle: 'short' }).format(new Date(value))

export const day = (value: string) =>
  new Intl.DateTimeFormat('en-GB', { dateStyle: 'long' }).format(new Date(`${value}T00:00`))

/** Now, in the form a datetime-local input takes. */
export function localNow(now = new Date()) {
  return new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

export const fullName = (person: { title?: string; firstName: string; lastName: string }) =>
  [person.title, person.firstName, person.lastName].filter(Boolean).join(' ')

export const doctorName = ({ doctor, doctorId }: Appointment) => (doctor ? fullName(doctor) : `Doctor ${doctorId}`)

export const patientName = ({ patient, patientId }: Appointment) =>
  patient ? fullName(patient) : `Patient ${patientId}`
