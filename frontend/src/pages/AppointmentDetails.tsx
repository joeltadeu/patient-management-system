import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { cancelAppointment, deleteAppointment, getAppointment } from '../api/appointments'
import { DeleteButton } from '../components/DeleteButton'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import { Loaded } from '../components/Loaded'
import { Notice } from '../components/Notice'
import { StatusBadge } from '../components/StatusBadge'
import { APPOINTMENT_TYPES } from '../constants'
import { dateTime, doctorName, patientName } from '../format'
import { useSession } from '../session/SessionProvider'

export function AppointmentDetails() {
  const { patientId: patientParam, id: idParam } = useParams()
  const patientId = Number(patientParam)
  const id = Number(idParam)
  const saved = useLocation().state?.saved
  const navigate = useNavigate()
  const { session } = useSession()
  const isAdmin = session?.role === 'ROLE_HEALTHCARE_ADMIN'
  const [cancelling, setCancelling] = useState(false)

  return (
    <main className="page">
      <p>
        <Link to={isAdmin ? `/patients/${patientId}/appointments` : '/appointments'}>Appointments</Link>
      </p>
      <Loaded loadKey={`appointment ${patientId} ${id}`} load={() => getAppointment(patientId, id)}>
        {(appointment, reload) => (
          <>
            <div className="title-row">
              <h1>{appointment.title}</h1>
              <StatusBadge status={appointment.status} />
            </div>
            {saved && <Notice good>The appointment is saved.</Notice>}
            <dl className="panel">
              <dt>When</dt>
              <dd>
                {dateTime(appointment.startTime)}, {appointment.duration} minutes
              </dd>
              <dt>Type</dt>
              <dd>{APPOINTMENT_TYPES[appointment.type]}</dd>
              <dt>Doctor</dt>
              <dd>
                {doctorName(appointment)}
                {appointment.doctor && `, ${appointment.doctor.speciality}`}
              </dd>
              <dt>Patient</dt>
              <dd>{patientName(appointment)}</dd>
              {appointment.description && (
                <>
                  <dt>Description</dt>
                  <dd>{appointment.description}</dd>
                </>
              )}
              {appointment.cancellationTime && (
                <>
                  <dt>Cancelled</dt>
                  <dd>
                    {dateTime(appointment.cancellationTime)}
                    {appointment.cancellationReason && `: ${appointment.cancellationReason}`}
                  </dd>
                </>
              )}
            </dl>
            {appointment.status === 'SCHEDULED' && (
              <div className="actions">
                <Link to="edit" className="button">
                  Change
                </Link>
                <button type="button" className="button quiet" onClick={() => setCancelling(!cancelling)}>
                  {cancelling ? 'Keep it' : 'Cancel appointment'}
                </button>
                {isAdmin && (
                  <DeleteButton
                    label="Delete"
                    question="Delete this appointment? This cannot be undone."
                    remove={() => deleteAppointment(patientId, id)}
                    onDone={() => navigate('/appointments')}
                  />
                )}
              </div>
            )}
            {cancelling && appointment.status === 'SCHEDULED' && (
              <section className="panel wide">
                <Form
                  submit="Confirm the cancellation"
                  onSubmit={async ({ reason }) => {
                    await cancelAppointment(patientId, id, reason)
                    reload()
                  }}
                >
                  <Field label="Why is it cancelled?">
                    <input name="reason" maxLength={100} required />
                  </Field>
                </Form>
              </section>
            )}
          </>
        )}
      </Loaded>
    </main>
  )
}
