import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { createDoctor, deleteDoctor, getDoctor, updateDoctor } from '../api/doctors'
import type { Doctor, DoctorInput } from '../api/types'
import { DeleteButton } from '../components/DeleteButton'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import type { FormValues } from '../components/Form'
import { Loaded } from '../components/Loaded'
import { Notice } from '../components/Notice'
import { PersonFields } from '../components/PersonFields'
import { SPECIALITIES } from '../constants'
import { fullName } from '../format'

const toInput = ({ specialityId, ...values }: FormValues) =>
  ({ ...values, specialityId: Number(specialityId) }) as unknown as DoctorInput

export function NewDoctor() {
  const navigate = useNavigate()
  return (
    <main className="page wide">
      <p>
        <Link to="/doctors">Doctors</Link>
      </p>
      <h1>Add a doctor</h1>
      <DoctorForm
        submit="Add doctor"
        save={async (values) => {
          const { id } = await createDoctor(toInput(values))
          navigate(`/doctors/${id}`, { replace: true, state: { created: true } })
        }}
      />
    </main>
  )
}

/** One doctor, for an administrator or for the doctor. Only administrators may delete. */
export function DoctorDetails({ id, admin = false }: { id: number; admin?: boolean }) {
  const created = useLocation().state?.created
  const navigate = useNavigate()
  const [saved, setSaved] = useState(false)

  return (
    <main className="page wide">
      {admin && (
        <p>
          <Link to="/doctors">Doctors</Link>
        </p>
      )}
      <Loaded loadKey={`doctor ${id}`} load={() => getDoctor(id)}>
        {(doctor, reload) => (
          <>
            <h1>{fullName(doctor)}</h1>
            {created && !saved && <Notice good>The doctor is added and can log in.</Notice>}
            {saved && <Notice good>The details are saved.</Notice>}
            <DoctorForm
              doctor={doctor}
              submit="Save"
              save={async (values) => {
                setSaved(false)
                await updateDoctor(id, toInput(values))
                setSaved(true)
                reload()
              }}
            />
            {admin && (
              <DeleteButton
                label="Delete doctor"
                question={`Delete ${fullName(doctor)}? Their login is disabled too.`}
                remove={() => deleteDoctor(id)}
                onDone={() => navigate('/doctors')}
              />
            )}
          </>
        )}
      </Loaded>
    </main>
  )
}

function DoctorForm(props: { doctor?: Doctor; submit: string; save: (values: FormValues) => Promise<void> }) {
  const { doctor, submit, save } = props
  return (
    <Form submit={submit} onSubmit={save}>
      <Field label="Title">
        <input name="title" defaultValue={doctor?.title ?? 'Dr.'} maxLength={45} required />
      </Field>
      <PersonFields person={doctor} />
      <div className="columns">
        <Field label="Speciality">
          <select
            name="specialityId"
            defaultValue={SPECIALITIES.find(({ name }) => name === doctor?.speciality)?.id ?? ''}
            required
          >
            <option value="" disabled>
              Choose a speciality
            </option>
            {SPECIALITIES.map(({ id, name }) => (
              <option key={id} value={id}>
                {name}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Department">
          <input name="department" defaultValue={doctor?.department} maxLength={100} required />
        </Field>
      </div>
      <Field label="Phone">
        <input type="tel" name="phone" defaultValue={doctor?.phone} maxLength={30} required />
      </Field>
    </Form>
  )
}
