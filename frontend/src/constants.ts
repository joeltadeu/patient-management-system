import type { AppointmentStatus } from './api/types'
import type { Role } from './session/session'

export const PAGE_SIZE = 10

export const ROLES: Record<Role, string> = {
  ROLE_HEALTHCARE_ADMIN: 'Administrator',
  ROLE_DOCTOR: 'Doctor',
  ROLE_PATIENT: 'Patient',
}

export const APPOINTMENT_STATUSES: Record<AppointmentStatus, string> = {
  SCHEDULED: 'Scheduled',
  CONFIRMED: 'Confirmed',
  PENDING: 'Pending',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
}

export const APPOINTMENT_TYPES: Record<string, string> = {
  CONSULTATION: 'Consultation',
  ANNUAL_PHYSICAL: 'Annual physical',
  FOLLOW_UP: 'Follow-up',
  VACCINATION: 'Vaccination',
  EMERGENCY_VISIT: 'Emergency visit',
  SICK_VISIT: 'Sick visit',
  THERAPY_SESSION: 'Therapy session',
  PRE_OPERATIVE_CHECKUP: 'Pre-operative check-up',
  POS_OPERATIVE_CHECKUP: 'Post-operative check-up',
}

// the same rule as CreateUserRequest in lib-models-pms
export const PASSWORD_PATTERN = '(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}'
export const PASSWORD_HINT = 'At least 8 characters, with a capital letter, a number and one of @$!%*?&'
