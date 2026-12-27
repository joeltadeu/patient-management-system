import { useSearchParams } from 'react-router'
import { query } from '../api/client'
import { PAGE_SIZE } from '../constants'

/** Keeps the filters and the page in the address, so a reload or a shared link shows the same list. */
export function useFilters<K extends string>(names: readonly K[]) {
  const [params, setParams] = useSearchParams()
  const values = Object.fromEntries(names.map((name) => [name, params.get(name) ?? ''])) as Record<K, string>
  const page = Number(params.get('page') ?? 0)
  return {
    values,
    page,
    paging: { pageNumber: page, pageSize: PAGE_SIZE },
    apply: (next: Record<string, string>) => setParams(query(next)),
    setPage: (next: number) => setParams(query({ ...values, page: next })),
  }
}
