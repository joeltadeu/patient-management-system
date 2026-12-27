import type { ReactNode } from 'react'
import type { Page } from '../api/types'
import { useLoad } from '../hooks/useLoad'
import { Failure } from './Failure'
import { Notice } from './Notice'
import { Pager } from './Pager'

type Props<T> = {
  /** Changes when something else must be loaded. */
  loadKey: string
  load: () => Promise<Page<T>>
  page: number
  onPage: (page: number) => void
  empty: string
  children: (item: T) => ReactNode
}

/** A page of cards, with its loading, empty and error states. */
export function PagedList<T extends { id: number }>({ loadKey, load, page, onPage, empty, children }: Props<T>) {
  const { data, error, reload } = useLoad(loadKey, load)
  if (error) return <Failure error={error} retry={reload} />
  if (!data) return <p>Loading…</p>
  if (data.totalElements === 0) return <Notice>{empty}</Notice>
  return (
    <>
      <ul className="cards">
        {data.content.map((item) => (
          <li key={item.id} className="card">
            {children(item)}
          </li>
        ))}
      </ul>
      <Pager page={page} totalPages={data.totalPages} onChange={onPage} />
    </>
  )
}
