export function Pager(props: { page: number; totalPages: number; onChange: (page: number) => void }) {
  const { page, totalPages, onChange } = props
  if (totalPages < 2) return null
  return (
    <nav className="pager" aria-label="Pages">
      <button type="button" className="button quiet" disabled={page === 0} onClick={() => onChange(page - 1)}>
        Previous
      </button>
      <span>
        Page {page + 1} of {totalPages}
      </span>
      <button
        type="button"
        className="button quiet"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        Next
      </button>
    </nav>
  )
}
