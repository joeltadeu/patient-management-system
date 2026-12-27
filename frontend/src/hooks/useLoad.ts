import { useCallback, useEffect, useState } from 'react'

/** Loads data when the page opens or the key changes, and drops answers that arrive too late. */
export function useLoad<T>(key: string, load: () => Promise<T>) {
  const [state, setState] = useState<{ key?: string; data?: T; error?: string }>({})
  const [version, setVersion] = useState(0)
  useEffect(() => {
    let current = true
    load().then(
      (data) => current && setState({ key, data }),
      (error: Error) => current && setState({ key, error: error.message }),
    )
    return () => {
      current = false
    }
    // the key says what is loaded; the function is new on every render
  }, [key, version])
  const reload = useCallback(() => setVersion((v) => v + 1), [])
  const fresh = state.key === key
  return { data: fresh ? state.data : undefined, error: fresh ? state.error : undefined, reload }
}
