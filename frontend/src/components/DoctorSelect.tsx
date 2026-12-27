import { listDoctorNames } from '../api/doctors'
import { fullName } from '../format'
import { ChoiceField } from './ChoiceField'

type Props = { chosen?: { id: number; name: string }; optional?: boolean }

export function DoctorSelect({ chosen, optional }: Props) {
  // shortcut: offers the first 100 doctors by name, search by name when there are more
  async function load() {
    const { content } = await listDoctorNames({ pageNumber: 0, pageSize: 100 })
    const doctors = content.map((doctor) => ({ value: doctor.id, label: `${fullName(doctor)}, ${doctor.speciality}` }))
    const isMissing = chosen && !doctors.some(({ value }) => value === chosen.id)
    return isMissing ? [{ value: chosen.id, label: chosen.name }, ...doctors] : doctors
  }
  return (
    <ChoiceField
      label="Doctor"
      name="doctorId"
      load={load}
      isChosen={({ value }) => value === chosen?.id}
      empty={optional ? 'Any' : 'Choose a doctor'}
      optional={optional}
    />
  )
}
