import { useEffect, useState } from 'react'

const PAUSE = 250

/** Follows a value that someone types, once they pause. */
export function useDebounced(value: string) {
  const [settled, setSettled] = useState(value)
  useEffect(() => {
    const timer = setTimeout(() => setSettled(value), PAUSE)
    return () => clearTimeout(timer)
  }, [value])
  return settled
}
