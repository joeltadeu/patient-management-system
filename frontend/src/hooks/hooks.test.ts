import { act, renderHook, waitFor } from '@testing-library/react'
import { expect, test } from 'vitest'
import { useAction } from './useAction'
import { useLoad } from './useLoad'

test('useLoad drops an answer that arrives after the key changed', async () => {
  const answers: Record<string, (value: string) => void> = {}
  const { result, rerender } = renderHook(
    ({ key }) => useLoad(key, () => new Promise<string>((resolve) => (answers[key] = resolve))),
    { initialProps: { key: 'old' } },
  )
  rerender({ key: 'new' })
  await act(async () => answers.old('old data'))
  expect(result.current.data).toBeUndefined()
  await act(async () => answers.new('new data'))
  expect(result.current.data).toBe('new data')
})

test('useLoad keeps the error, and loads again on demand', async () => {
  let calls = 0
  const { result } = renderHook(() =>
    useLoad('key', async () => {
      if (calls++ === 0) throw new Error('Down')
      return 'data'
    }),
  )
  await waitFor(() => expect(result.current.error).toBe('Down'))
  act(() => result.current.reload())
  await waitFor(() => expect(result.current.data).toBe('data'))
  expect(result.current.error).toBeUndefined()
})

test('useAction says if the action worked', async () => {
  const { result } = renderHook(() => useAction())
  await act(async () => expect(await result.current.run(() => Promise.reject(new Error('No')))).toBe(false))
  expect(result.current.error).toBe('No')
  await act(async () => expect(await result.current.run(async () => {})).toBe(true))
  expect(result.current).toMatchObject({ error: '', busy: false })
})
