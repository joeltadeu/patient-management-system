import { useEffect, useId, useRef, useState } from 'react'
import { getDoctor, listDoctorNames } from '../api/doctors'
import type { DoctorName } from '../api/types'
import { fullName } from '../format'
import { useDebounced } from '../hooks/useDebounced'
import { useLoad } from '../hooks/useLoad'
import { Failure } from './Failure'
import { Field } from './Field'
import { Loaded } from './Loaded'

const MATCHES = 20

type Chosen = { id: number; name: string }
type Props = { chosen?: { id: number; name?: string }; optional?: boolean }

const label = (doctor: DoctorName) => `${fullName(doctor)}, ${doctor.speciality}`

/** The text to choose each doctor by. Two with the same text also show their number. */
function byLabel(doctors: DoctorName[]) {
  const labels = doctors.map(label)
  const isShared = (text: string) => labels.indexOf(text) !== labels.lastIndexOf(text)
  return Object.fromEntries(
    doctors.map(({ id }, i) => [isShared(labels[i]) ? `${labels[i]} (number ${id})` : labels[i], id]),
  )
}

/** Finds a doctor while someone types a name or a speciality, and hands over the number as `doctorId`. */
export function DoctorSelect({ chosen, optional = false }: Props) {
  if (!chosen) return <DoctorSearch optional={optional} />
  const { id, name } = chosen
  if (name) return <DoctorSearch chosen={{ id, name }} optional={optional} />
  return (
    <Loaded loadKey={`doctor ${id}`} load={() => getDoctor(id)}>
      {(doctor) => <DoctorSearch chosen={{ id, name: label(doctor) }} optional={optional} />}
    </Loaded>
  )
}

function DoctorSearch({ chosen, optional }: { chosen?: Chosen; optional: boolean }) {
  const [text, setText] = useState(chosen?.name ?? '')
  const [found, setFound] = useState<Record<string, number>>(chosen ? { [chosen.name]: chosen.id } : {})
  const search = useDebounced(text)
  const { data, error, reload } = useLoad(`doctors ${search}`, async () => {
    const { content } = await listDoctorNames({ search, pageNumber: 0, pageSize: MATCHES })
    setFound((before) => ({ ...before, ...byLabel(content) }))
    return content
  })
  const input = useRef<HTMLInputElement>(null)
  const list = useId()
  const id = found[text]

  useEffect(() => {
    input.current?.setCustomValidity(text && !id ? 'Choose a doctor from the list' : '')
  }, [text, id])

  return (
    <>
      <Field label="Doctor" hint={!id && data?.length === 0 ? 'No doctor found' : undefined}>
        <input
          ref={input}
          type="search"
          list={list}
          value={text}
          onChange={(event) => setText(event.target.value)}
          placeholder={optional ? 'Any' : 'Type a name or speciality'}
          maxLength={100}
          autoComplete="off"
          required={!optional}
        />
        <input type="hidden" name="doctorId" value={id ?? ''} />
        <datalist id={list}>
          {Object.keys(found).map((name) => (
            <option key={name} value={name} />
          ))}
        </datalist>
      </Field>
      {error && <Failure error={error} retry={reload} />}
    </>
  )
}
