import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { createPatient, deletePatient, getPatient, getPatientLogin, retryPatientLogin, updatePatient } from '../api/patients'
import type { Patient, PatientInput } from '../api/types'
import { DeleteButton } from '../components/DeleteButton'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import type { FormValues } from '../components/Form'
import { Loaded } from '../components/Loaded'
import { LoginStatus } from '../components/LoginStatus'
import { Notice } from '../components/Notice'
import { PersonFields } from '../components/PersonFields'
import { fullName, localNow } from '../format'
import { useSession } from '../session/SessionProvider'

const toInput = (values: FormValues) => values as unknown as PatientInput

export function NewPatient() {
  const navigate = useNavigate()
  return (
    <main className="page wide">
      <p>
        <Link to="/patients">Patients</Link>
      </p>
      <h1>Add a patient</h1>
      <PatientForm
        submit="Add patient"
        save={async (values) => {
          const { id } = await createPatient(toInput(values))
          navigate(`/patients/${id}`, { replace: true, state: { created: true } })
        }}
      />
    </main>
  )
}

/** One patient, for an administrator or for the patient. Only administrators may delete. */
export function PatientDetails({ id, admin = false }: { id: number; admin?: boolean }) {
  const created = useLocation().state?.created
  const navigate = useNavigate()
  const [saved, setSaved] = useState(false)
  const { setEmail } = useSession()

  return (
    <main className="page wide">
      {admin && (
        <p>
          <Link to="/patients">Patients</Link>
        </p>
      )}
      <Loaded loadKey={`patient ${id}`} load={() => getPatient(id)}>
        {(patient, reload) => (
          <>
            <div className="title-row">
              <h1>{fullName(patient)}</h1>
              {admin && (
                <Link to={`/patients/${id}/appointments`} className="button quiet">
                  Appointments
                </Link>
              )}
            </div>
            {created && !saved && <Notice good>The patient is added.</Notice>}
            {saved && <Notice good>The details are saved.</Notice>}
            <LoginStatus
              loadKey={`login of patient ${id} ${saved}`}
              load={() => getPatientLogin(id)}
              retry={admin ? () => retryPatientLogin(id) : undefined}
              changed={created || saved}
            />
            <PatientForm
              patient={patient}
              submit="Save"
              save={async (values) => {
                setSaved(false)
                await updatePatient(id, toInput(values))
                if (!admin) setEmail(values.email) // it is also their login
                setSaved(true)
                reload()
              }}
            />
            {admin && (
              <DeleteButton
                label="Delete patient"
                question={`Delete ${fullName(patient)}? Their login is disabled too.`}
                remove={() => deletePatient(id)}
                onDone={() => navigate('/patients')}
              />
            )}
          </>
        )}
      </Loaded>
    </main>
  )
}

function PatientForm(props: { patient?: Patient; submit: string; save: (values: FormValues) => Promise<void> }) {
  const { patient, submit, save } = props
  return (
    <Form submit={submit} onSubmit={save}>
      <PersonFields person={patient} />
      <Field label="Date of birth">
        <input
          type="date"
          name="dateOfBirth"
          defaultValue={patient?.dateOfBirth}
          max={localNow().slice(0, 10)}
          required
        />
      </Field>
      <Field label="Address">
        <input name="address" defaultValue={patient?.address} maxLength={150} required />
      </Field>
    </Form>
  )
}
