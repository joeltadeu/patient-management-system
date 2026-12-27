import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { onUnauthorized } from '../api/client'
import { readSession, storeSession } from './session'
import type { Session } from './session'

type SessionState = {
  session: Session | null
  setSession: (session: Session | null) => void
  setEmail: (email: string) => void
}

const Context = createContext<SessionState>({ session: null, setSession: () => {}, setEmail: () => {} })

export function SessionProvider({ children }: { children: ReactNode }) {
  const [session, setState] = useState(readSession)
  const setSession = useCallback((next: Session | null) => {
    storeSession(next)
    setState(next)
  }, [])
  // reads the stored session, because the client may have renewed its tokens
  const setEmail = useCallback((email: string) => setSession({ ...readSession()!, email }), [setSession])
  useEffect(() => onUnauthorized(() => setSession(null)), [setSession])
  return <Context value={{ session, setSession, setEmail }}>{children}</Context>
}

export const useSession = () => useContext(Context)
