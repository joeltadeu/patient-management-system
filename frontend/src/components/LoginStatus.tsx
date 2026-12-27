import { useEffect } from 'react'
import type { LoginStatus as Status } from '../api/types'
import { useAction } from '../hooks/useAction'
import { useLoad } from '../hooks/useLoad'
import { Failure } from './Failure'
import { Notice } from './Notice'

const CHECK_AGAIN = 2000

type Props = {
  loadKey: string
  load: () => Promise<Status>
  /** Only for those who may try a failed change again. */
  retry?: () => Promise<unknown>
  /** Something was just saved, so also say when the login has it. */
  changed: boolean
}

/** The login of a person changes a moment after the person. This follows it until it is done. */
export function LoginStatus({ loadKey, load, retry, changed }: Props) {
  const { data, error, reload } = useLoad(loadKey, load)
  const { error: retryError, run } = useAction()
  const isPending = data?.status === 'PENDING'

  useEffect(() => {
    if (!isPending) return
    const timer = setTimeout(reload, CHECK_AGAIN)
    return () => clearTimeout(timer)
  }, [data, isPending, reload])

  async function tryAgain() {
    if (retry && (await run(retry))) reload()
  }

  if (error || retryError) return <Failure error={error ?? retryError} retry={reload} />
  if (isPending) return <Notice>The login is being updated…</Notice>
  if (data?.status === 'FAILED') {
    return <Failure error={`The login is not updated. ${data.error}.`} retry={retry && tryAgain} />
  }
  return data && changed ? <Notice good>The login is up to date.</Notice> : null
}
