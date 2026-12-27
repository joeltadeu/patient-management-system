import type { Role } from '../session/session'

export type Tokens = { accessToken: string; refreshToken: string }
export type Page<T> = { content: T[]; totalElements: number; totalPages: number }
export type Paging = { pageNumber: number; pageSize: number }

export type Doctor = {
  id: number
  firstName: string
  lastName: string
  title: string
  speciality: string
  email: string
  phone: string
  department: string
}
export type DoctorName = Pick<Doctor, 'id' | 'firstName' | 'lastName' | 'title' | 'speciality'>
export type Speciality = { id: number; name: string }
export type DoctorInput = Omit<Doctor, 'id' | 'speciality'> & { specialityId: number; initialPassword?: string }
export type DoctorFilters = { firstName?: string; lastName?: string; email?: string; speciality?: string }

export type Patient = {
  id: number
  firstName: string
  lastName: string
  email: string
  address: string
  dateOfBirth: string
}
export type PatientInput = Omit<Patient, 'id'> & { initialPassword?: string }
export type PatientFilters = { firstName?: string; lastName?: string; email?: string }

/** The login follows the person a moment later. `error` says why it failed. */
export type LoginStatus = { status: 'UP_TO_DATE' | 'PENDING' | 'FAILED'; error?: string }

export type AppointmentStatus = 'SCHEDULED' | 'CONFIRMED' | 'COMPLETED' | 'CANCELLED' | 'PENDING'

/** When the doctor or patient service is down, only `doctorId` or `patientId` comes, not the person. */
export type Appointment = {
  id: number
  patient?: Pick<Patient, 'id' | 'firstName' | 'lastName'> & { email?: string }
  patientId?: number
  doctor?: DoctorName
  doctorId?: number
  startTime: string
  endTime: string
  duration: number
  title: string
  description?: string
  type: string
  status: AppointmentStatus
  cancellationTime?: string
  cancellationReason?: string
}
export type AppointmentInput = {
  doctorId: number
  startTime: string
  type: string
  title: string
  description: string
}
export type AppointmentFilters = { status?: string; doctorId?: string; startDate?: string; endDate?: string }

export type LoginInput = { email: string; password: string; role: Role; domainId?: number }
export type Login = { id: number; email: string; role: Role; domainId?: number }
