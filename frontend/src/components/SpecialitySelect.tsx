import { listSpecialities } from '../api/doctors'
import { ChoiceField } from './ChoiceField'

export function SpecialitySelect({ chosen }: { chosen?: string }) {
  return (
    <ChoiceField
      label="Speciality"
      name="specialityId"
      load={async () => (await listSpecialities()).map(({ id, name }) => ({ value: id, label: name }))}
      isChosen={({ label }) => label === chosen}
      empty="Choose a speciality"
    />
  )
}
