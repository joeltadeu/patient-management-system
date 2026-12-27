import type { AppointmentStatus } from '../api/types'
import { APPOINTMENT_STATUSES } from '../constants'

export function StatusBadge({ status }: { status: AppointmentStatus }) {
  return <span className={`badge ${status.toLowerCase()}`}>{APPOINTMENT_STATUSES[status]}</span>
}
