export function Failure({ error, retry }: { error: string; retry?: () => void }) {
  return (
    <div className="notice bad" role="alert">
      {error}
      {retry && (
        <button type="button" className="link" onClick={retry}>
          Try again
        </button>
      )}
    </div>
  )
}
