import { useNavigate, useParams } from 'react-router'
import { createAppointment, getAppointment, updateAppointment } from '../api/appointments'
import type { Appointment, AppointmentInput } from '../api/types'
import { DoctorNumber } from '../components/DoctorNumber'
import { DoctorSelect } from '../components/DoctorSelect'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import type { FormValues } from '../components/Form'
import { Loaded } from '../components/Loaded'
import { Options } from '../components/Options'
import { APPOINTMENT_TYPES } from '../constants'
import { doctorName, localNow } from '../format'
import { useSession } from '../session/SessionProvider'

const toInput = ({ doctorId, startTime, type, title, description }: FormValues): AppointmentInput => ({
  doctorId: Number(doctorId),
  startTime,
  type,
  title,
  description,
})

/** Books an appointment, or changes the one in the address. */
export function AppointmentForm() {
  const { patientId: patientParam, id } = useParams()
  const patientId = Number(patientParam)

  if (!id) {
    return (
      <main className="page wide">
        <h1>Book an appointment</h1>
        <Fields submit="Book" save={(values) => createAppointment(patientId, toInput(values))} />
      </main>
    )
  }
  return (
    <main className="page wide">
      <h1>Change the appointment</h1>
      <Loaded loadKey={`appointment ${patientId} ${id}`} load={() => getAppointment(patientId, Number(id))}>
        {(appointment) => (
          <Fields
            appointment={appointment}
            submit="Save"
            save={(values) => updateAppointment(patientId, appointment.id, toInput(values))}
          />
        )}
      </Loaded>
    </main>
  )
}

type FieldsProps = {
  appointment?: Appointment
  submit: string
  save: (values: FormValues) => Promise<Appointment>
}

function Fields({ appointment, submit, save }: FieldsProps) {
  const { patientId } = useParams()
  const { session } = useSession()
  const navigate = useNavigate()
  const DoctorField = session?.role === 'ROLE_HEALTHCARE_ADMIN' ? DoctorSelect : DoctorNumber
  const doctorId = appointment?.doctor?.id ?? appointment?.doctorId

  return (
    <Form
      submit={submit}
      onSubmit={async (values) => {
        const { id } = await save(values)
        navigate(`/patients/${patientId}/appointments/${id}`, { replace: true, state: { saved: true } })
      }}
    >
      <Field label="Title">
        <input name="title" defaultValue={appointment?.title} maxLength={100} required />
      </Field>
      <DoctorField chosen={appointment && doctorId ? { id: doctorId, name: doctorName(appointment) } : undefined} />
      <div className="columns">
        <Field label="Date and time">
          <input
            type="datetime-local"
            name="startTime"
            defaultValue={appointment?.startTime.slice(0, 16)}
            min={localNow()}
            required
          />
        </Field>
        <Field label="Type">
          <select name="type" defaultValue={appointment?.type}>
            <Options of={APPOINTMENT_TYPES} />
          </select>
        </Field>
      </div>
      <Field label="Description">
        <textarea name="description" rows={4} defaultValue={appointment?.description} />
      </Field>
    </Form>
  )
}
