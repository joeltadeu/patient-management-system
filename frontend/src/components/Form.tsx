import type { FormEvent, ReactNode } from 'react'
import { useAction } from '../hooks/useAction'
import { Failure } from './Failure'

export type FormValues = Record<string, string>

/** Hands over the trimmed fields by name, and shows the error when saving fails. */
export function Form(props: { submit: string; onSubmit: (values: FormValues) => Promise<unknown>; children: ReactNode }) {
  const { busy, error, run } = useAction()

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const fields = [...new FormData(event.currentTarget)]
    run(() => props.onSubmit(Object.fromEntries(fields.map(([name, value]) => [name, String(value).trim()]))))
  }

  return (
    <form className="stack" onSubmit={submit}>
      {props.children}
      {error && <Failure error={error} />}
      <button className="button" disabled={busy}>
        {props.submit}
      </button>
    </form>
  )
}
