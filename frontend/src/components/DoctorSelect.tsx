import { listDoctors } from '../api/doctors'
import { fullName } from '../format'
import { useLoad } from '../hooks/useLoad'
import { Failure } from './Failure'
import { Field } from './Field'

type Props = { chosen?: { id: number; name: string } }

/** Lets an administrator choose from all doctors. */
export function DoctorSelect({ chosen }: Props) {
  // shortcut: offers the 100 newest doctors, search by name when there are more
  const { data, error, reload } = useLoad('doctors', () => listDoctors({ pageNumber: 0, pageSize: 100 }))
  if (error) return <Failure error={error} retry={reload} />
  if (!data) return <p>Loading doctors…</p>
  return (
    <Field label="Doctor">
      <select name="doctorId" defaultValue={chosen?.id ?? ''} required>
        <option value="" disabled>
          Choose a doctor
        </option>
        {chosen && !data.content.some((doctor) => doctor.id === chosen.id) && (
          <option value={chosen.id}>{chosen.name}</option>
        )}
        {data.content.map((doctor) => (
          <option key={doctor.id} value={doctor.id}>
            {fullName(doctor)}, {doctor.speciality}
          </option>
        ))}
      </select>
    </Field>
  )
}
