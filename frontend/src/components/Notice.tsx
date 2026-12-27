import type { ReactNode } from 'react'

export function Notice({ good = false, children }: { good?: boolean; children: ReactNode }) {
  return (
    <p className={good ? 'notice good' : 'notice'} role="status">
      {children}
    </p>
  )
}
