import { useState } from 'react'
import { getDoctor } from '../api/doctors'
import { fullName } from '../format'
import { useLoad } from '../hooks/useLoad'
import { Field } from './Field'

/** Patients may look up a doctor by number, but not list them all, so they type it and see who it is. */
export function DoctorNumber({ chosen }: { chosen?: { id: number } }) {
  const [id, setId] = useState(chosen ? String(chosen.id) : '')
  const { data, error } = useLoad(`doctor ${id}`, async () => (id ? getDoctor(Number(id)) : undefined))
  const found = data ? `${fullName(data)}, ${data.speciality}` : error
  return (
    <Field label="Doctor number" hint={found ?? 'Your clinic gives you this number'}>
      <input type="number" name="doctorId" min={1} value={id} onChange={(e) => setId(e.target.value)} required />
    </Field>
  )
}
