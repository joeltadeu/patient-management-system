import { Link } from 'react-router'
import { listAllAppointments, listAppointments } from '../api/appointments'
import type { Appointment } from '../api/types'
import { Field } from '../components/Field'
import { FilterBar } from '../components/FilterBar'
import { Options } from '../components/Options'
import { PagedList } from '../components/PagedList'
import { StatusBadge } from '../components/StatusBadge'
import { APPOINTMENT_STATUSES, APPOINTMENT_TYPES } from '../constants'
import { dateTime, doctorName, patientName } from '../format'
import { useFilters } from '../hooks/useFilters'

const FILTERS = ['status', 'doctorId', 'startDate', 'endDate'] as const

/** The appointments of one patient, or of everyone. */
export function Appointments({ patientId, title }: { patientId?: number; title: string }) {
  const { values, page, paging, apply, setPage } = useFilters(FILTERS)
  const filters = { ...values, ...paging }
  const key = `appointments ${patientId} ${JSON.stringify(filters)}`

  return (
    <main className="page">
      <div className="title-row">
        <h1>{title}</h1>
        {patientId ? (
          <Link to={`/patients/${patientId}/appointments/new`} className="button">
            Book an appointment
          </Link>
        ) : (
          <span className="meta">To book one, open the patient first</span>
        )}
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
        <Field label="Doctor number">
          <input type="number" name="doctorId" min={1} defaultValue={values.doctorId} />
        </Field>
      </FilterBar>
      <PagedList
        loadKey={key}
        load={() => (patientId ? listAppointments(patientId, filters) : listAllAppointments(filters))}
        page={page}
        onPage={setPage}
        empty="No appointments found."
      >
        {(appointment) => <AppointmentCard appointment={appointment} showPatient={!patientId} />}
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
