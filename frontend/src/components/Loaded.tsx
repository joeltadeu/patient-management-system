import type { ReactNode } from 'react'
import { useLoad } from '../hooks/useLoad'
import { Failure } from './Failure'

type Props<T> = { loadKey: string; load: () => Promise<T>; children: (data: T, reload: () => void) => ReactNode }

/** Shows its content once the data is there. */
export function Loaded<T>({ loadKey, load, children }: Props<T>) {
  const { data, error, reload } = useLoad(loadKey, load)
  if (error) return <Failure error={error} retry={reload} />
  if (data === undefined) return <p>Loading…</p>
  return children(data, reload)
}
