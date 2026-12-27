import { Link } from 'react-router'
import { listAllAppointments, listAppointments, listDoctorAppointments } from '../api/appointments'
import type { Appointment, AppointmentFilters, Paging } from '../api/types'
import { DoctorSelect } from '../components/DoctorSelect'
import { Field } from '../components/Field'
import { FilterBar } from '../components/FilterBar'
import { Options } from '../components/Options'
import { PagedList } from '../components/PagedList'
import { StatusBadge } from '../components/StatusBadge'
import { APPOINTMENT_STATUSES, APPOINTMENT_TYPES } from '../constants'
import { dateTime, doctorName, patientName } from '../format'
import { useFilters } from '../hooks/useFilters'

const FILTERS = ['status', 'doctorId', 'startDate', 'endDate'] as const

type Props = { title: string; patientId?: number; doctorId?: number }

function list({ patientId, doctorId }: Omit<Props, 'title'>, filters: AppointmentFilters & Paging) {
  if (doctorId) return listDoctorAppointments(doctorId, filters)
  return patientId ? listAppointments(patientId, filters) : listAllAppointments(filters)
}

/** The appointments of one patient, of one doctor, or of everyone. */
export function Appointments({ title, patientId, doctorId }: Props) {
  const { values, page, paging, apply, setPage } = useFilters(FILTERS)
  const filters = { ...values, ...paging }
  const key = `appointments ${patientId} ${doctorId} ${JSON.stringify(filters)}`

  return (
    <main className="page">
      <div className="title-row">
        <h1>{title}</h1>
        {patientId && (
          <Link to={`/patients/${patientId}/appointments/new`} className="button">
            Book an appointment
          </Link>
        )}
        {!patientId && !doctorId && <span className="meta">To book one, open the patient first</span>}
      </div>
      <FilterBar key={JSON.stringify(values)} apply={apply}>
        <Field label="Status">
          <select name="status" defaultValue={values.status}>
            <option value="">Any</option>
            <Options of={APPOINTMENT_STATUSES} />
          </select>
        </Field>
        <Field label="From">
          <input type="date" name="startDate" defaultValue={values.startDate} />
        </Field>
        <Field label="Until">
          <input type="date" name="endDate" defaultValue={values.endDate} />
        </Field>
        {!doctorId && (
          <DoctorSelect
            optional
            chosen={
              values.doctorId ? { id: Number(values.doctorId), name: `Doctor ${values.doctorId}` } : undefined
            }
          />
        )}
      </FilterBar>
      <PagedList
        loadKey={key}
        load={() => list({ patientId, doctorId }, filters)}
        page={page}
        onPage={setPage}
        empty="No appointments found."
      >
        {(appointment) =>
          doctorId ? (
            <VisitCard appointment={appointment} />
          ) : (
            <AppointmentCard appointment={appointment} showPatient={!patientId} />
          )
        }
      </PagedList>
    </main>
  )
}

function AppointmentCard({ appointment, showPatient }: { appointment: Appointment; showPatient: boolean }) {
  const patientId = appointment.patient?.id ?? appointment.patientId
  return (
    <>
      <div>
        <h2>
          <Link to={`/patients/${patientId}/appointments/${appointment.id}`}>{appointment.title}</Link>
        </h2>
        <p>{dateTime(appointment.startTime)}</p>
        <p className="meta">
          {APPOINTMENT_TYPES[appointment.type]} with {doctorName(appointment)}
          {showPatient && ` for ${patientName(appointment)}`}
        </p>
      </div>
      <StatusBadge status={appointment.status} />
    </>
  )
}

/** What a doctor sees. Only the patient and administrators may open or change an appointment. */
function VisitCard({ appointment }: { appointment: Appointment }) {
  return (
    <>
      <div>
        <h2>{appointment.title}</h2>
        <p>{dateTime(appointment.startTime)}</p>
        <p className="meta">
          {APPOINTMENT_TYPES[appointment.type]} for {patientName(appointment)}, {appointment.duration} minutes
        </p>
        {appointment.description && <p>{appointment.description}</p>}
      </div>
      <StatusBadge status={appointment.status} />
    </>
  )
}
