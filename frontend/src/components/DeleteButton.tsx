import { useAction } from '../hooks/useAction'
import { Failure } from './Failure'

type Props = { label: string; question: string; remove: () => Promise<unknown>; onDone: () => void }

/** Asks before it deletes. */
export function DeleteButton({ label, question, remove, onDone }: Props) {
  const { busy, error, run } = useAction()
  async function click() {
    if (confirm(question) && (await run(remove))) onDone()
  }
  return (
    <>
      <button type="button" className="button danger" disabled={busy} onClick={click}>
        {label}
      </button>
      {error && <Failure error={error} />}
    </>
  )
}
