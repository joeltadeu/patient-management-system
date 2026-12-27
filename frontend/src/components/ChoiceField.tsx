import { useLoad } from '../hooks/useLoad'
import { Failure } from './Failure'
import { Field } from './Field'

export type Choice = { value: number; label: string }

type Props = {
  label: string
  name: string
  load: () => Promise<Choice[]>
  isChosen?: (choice: Choice) => boolean
  /** Shown while nothing is chosen. */
  empty: string
  /** A filter may stay empty. */
  optional?: boolean
}

/** Lets someone choose from what the server offers. */
export function ChoiceField({ label, name, load, isChosen = () => false, empty, optional = false }: Props) {
  const { data, error, reload } = useLoad(name, load)
  if (error) return <Failure error={error} retry={reload} />
  if (!data) return <p>Loading…</p>
  return (
    <Field label={label}>
      <select name={name} defaultValue={data.find(isChosen)?.value ?? ''} required={!optional}>
        <option value="" disabled={!optional}>
          {empty}
        </option>
        {data.map((choice) => (
          <option key={choice.value} value={choice.value}>
            {choice.label}
          </option>
        ))}
      </select>
    </Field>
  )
}
