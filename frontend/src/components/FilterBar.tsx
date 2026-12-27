import type { FormEvent, ReactNode } from 'react'

/** Filters above a list. `apply` receives the fields by name, and nothing when they are cleared. */
export function FilterBar({ apply, children }: { apply: (values: Record<string, string>) => void; children: ReactNode }) {
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    apply(Object.fromEntries(new FormData(event.currentTarget)) as Record<string, string>)
  }
  return (
    <form className="filters" role="search" onSubmit={submit}>
      {children}
      <button className="button">Search</button>
      <button type="button" className="button quiet" onClick={() => apply({})}>
        Clear
      </button>
    </form>
  )
}
