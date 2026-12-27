import { api, query } from './client'
import type { Appointment, AppointmentFilters, AppointmentInput, Page, Paging } from './types'

const ofPatient = (patientId: number) => `/v1/patients/${patientId}/appointments`

/** Appointments of every patient. Only administrators may ask for them. */
export const listAllAppointments = (filters: AppointmentFilters & Paging) =>
  api<Page<Appointment>>(`/v1/appointments?${query(filters)}`)

export const listAppointments = (patientId: number, filters: AppointmentFilters & Paging) =>
  api<Page<Appointment>>(`${ofPatient(patientId)}?${query(filters)}`)

/** The appointments of a doctor, with only the name of each patient. */
export const listDoctorAppointments = (doctorId: number, filters: AppointmentFilters & Paging) =>
  api<Page<Appointment>>(`/v1/doctors/${doctorId}/appointments?${query(filters)}`)

export const getAppointment = (patientId: number, id: number) => api<Appointment>(`${ofPatient(patientId)}/${id}`)

export const createAppointment = (patientId: number, body: AppointmentInput) =>
  api<Appointment>(ofPatient(patientId), { method: 'POST', body })

export const updateAppointment = (patientId: number, id: number, body: AppointmentInput) =>
  api<Appointment>(`${ofPatient(patientId)}/${id}`, { method: 'PUT', body })

export const cancelAppointment = (patientId: number, id: number, reason: string) =>
  api<Appointment>(`${ofPatient(patientId)}/${id}/cancel`, { method: 'POST', body: { reason } })

export const deleteAppointment = (patientId: number, id: number) =>
  api<void>(`${ofPatient(patientId)}/${id}`, { method: 'DELETE' })
