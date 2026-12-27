import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test, vi } from 'vitest'
import { doctor, mockApi, page } from '../test/helpers'
import { DeleteButton } from './DeleteButton'
import { DoctorSelect } from './DoctorSelect'
import { FilterBar } from './FilterBar'
import { Form } from './Form'
import { LoginStatus } from './LoginStatus'
import { PagedList } from './PagedList'
import { Pager } from './Pager'
import { PersonFields } from './PersonFields'

test('Form hands over trimmed values and shows why saving failed', async () => {
  const save = vi.fn().mockRejectedValue(new Error('Email is taken'))
  render(
    <Form submit="Save" onSubmit={save}>
      <input name="city" aria-label="City" />
    </Form>,
  )
  await userEvent.type(screen.getByLabelText('City'), '  Cork ')
  await userEvent.click(screen.getByRole('button', { name: 'Save' }))
  expect(save).toHaveBeenCalledWith({ city: 'Cork' })
  expect((await screen.findByRole('alert')).textContent).toBe('Email is taken')
})

test('FilterBar applies the fields, and clears them', async () => {
  const apply = vi.fn()
  render(
    <FilterBar apply={apply}>
      <input name="email" aria-label="Email" />
    </FilterBar>,
  )
  await userEvent.type(screen.getByLabelText('Email'), 'ann{Enter}')
  expect(apply).toHaveBeenLastCalledWith({ email: 'ann' })
  await userEvent.click(screen.getByRole('button', { name: 'Clear' }))
  expect(apply).toHaveBeenLastCalledWith({})
})

test('Pager moves inside its limits, and hides for one page', async () => {
  const onChange = vi.fn()
  const { rerender, container } = render(<Pager page={0} totalPages={2} onChange={onChange} />)
  expect(screen.getByRole('button', { name: 'Previous' })).toHaveProperty('disabled', true)
  await userEvent.click(screen.getByRole('button', { name: 'Next' }))
  expect(onChange).toHaveBeenLastCalledWith(1)
  rerender(<Pager page={1} totalPages={2} onChange={onChange} />)
  expect(screen.getByRole('button', { name: 'Next' })).toHaveProperty('disabled', true)
  await userEvent.click(screen.getByRole('button', { name: 'Previous' }))
  expect(onChange).toHaveBeenLastCalledWith(0)
  rerender(<Pager page={0} totalPages={1} onChange={onChange} />)
  expect(container.childElementCount).toBe(0)
})

test('PagedList recovers from an error', async () => {
  const load = vi.fn().mockRejectedValueOnce(new Error('Down')).mockResolvedValue(page([{ id: 1 }]))
  render(
    <PagedList loadKey="k" load={load} page={0} onPage={() => {}} empty="None">
      {(item) => `Item ${item.id}`}
    </PagedList>,
  )
  await userEvent.click(await screen.findByRole('button', { name: 'Try again' }))
  expect(await screen.findByText('Item 1')).toBeDefined()
})

test('DeleteButton asks first, and stays when deleting fails', async () => {
  const ask = vi.fn().mockReturnValueOnce(false).mockReturnValue(true)
  vi.stubGlobal('confirm', ask)
  const remove = vi.fn().mockRejectedValueOnce(new Error('In use')).mockResolvedValue(undefined)
  const onDone = vi.fn()
  render(<DeleteButton label="Delete" question="Sure?" remove={remove} onDone={onDone} />)
  const button = screen.getByRole('button', { name: 'Delete' })

  await userEvent.click(button)
  expect(remove).not.toHaveBeenCalled()
  await userEvent.click(button)
  expect(await screen.findByText('In use')).toBeDefined()
  expect(onDone).not.toHaveBeenCalled()
  await userEvent.click(button)
  expect(onDone).toHaveBeenCalledOnce()
})

test('PersonFields asks for a password only for a new person', () => {
  const { rerender } = render(<PersonFields />)
  expect(screen.getByLabelText(/^First password/)).toBeDefined()
  rerender(<PersonFields person={doctor} />)
  expect(screen.queryByLabelText(/^First password/)).toBeNull()
})

const DOCTORS = 'GET /v1/doctors/names'
const inputFor = (label: string) => screen.findByLabelText<HTMLInputElement>(label)
const chosenId = () => document.querySelector<HTMLInputElement>('[name=doctorId]')!.value

test('DoctorSelect asks the server for what is typed, and hands over the number', async () => {
  const { calls } = mockApi({})
  render(<DoctorSelect />)
  const input = await inputFor('Doctor')
  await userEvent.type(input, 'byrne')
  await waitFor(() => expect(calls.at(-1)?.url).toContain('/names?search=byrne&pageNumber=0&pageSize=20'))
  expect(chosenId()).toBe('')
  expect(input.validationMessage).toBe('Choose a doctor from the list')
  await userEvent.clear(input)
  await userEvent.type(input, 'Dr. Mary Byrne, Cardiology')
  expect(chosenId()).toBe('3')
  expect(input.validationMessage).toBe('')
})

test('DoctorSelect keeps a chosen doctor that is not in the list', async () => {
  mockApi({})
  render(<DoctorSelect chosen={{ id: 99, name: 'Dr. Old' }} />)
  expect((await inputFor('Doctor')).value).toBe('Dr. Old')
  expect(chosenId()).toBe('99')
})

test('DoctorSelect finds the name of a chosen number', async () => {
  mockApi({ 'GET /v1/doctors/3': doctor })
  render(<DoctorSelect optional chosen={{ id: 3 }} />)
  expect((await inputFor('Doctor')).value).toBe('Dr. Mary Byrne, Cardiology')
  expect(chosenId()).toBe('3')
})

test('DoctorSelect tells two doctors with the same name apart', async () => {
  mockApi({ [DOCTORS]: page([doctor, { ...doctor, id: 4 }]) })
  render(<DoctorSelect />)
  await userEvent.type(await inputFor('Doctor'), 'Dr. Mary Byrne, Cardiology (number 4)')
  await waitFor(() => expect(chosenId()).toBe('4'))
})

test('DoctorSelect says when nobody matches, and shows an error', async () => {
  const answers: Record<string, unknown> = { [DOCTORS]: page([]) }
  mockApi(answers)
  render(<DoctorSelect />)
  expect(await screen.findByText('No doctor found')).toBeDefined()
  answers[DOCTORS] = { status: 503, body: { description: 'Doctors are away' } }
  await userEvent.type(screen.getByLabelText(/^Doctor/), 'x')
  expect(await screen.findByRole('alert')).toHaveProperty('textContent', 'Doctors are awayTry again')
})

test('DoctorSelect must have a doctor in a form, and may be empty in a filter', async () => {
  mockApi({})
  const { rerender } = render(<DoctorSelect />)
  expect((await inputFor('Doctor')).required).toBe(true)
  rerender(<DoctorSelect optional />)
  expect((await inputFor('Doctor')).required).toBe(false)
})

test('LoginStatus waits until the login is done', async () => {
  vi.useFakeTimers({ shouldAdvanceTime: true })
  const load = vi.fn().mockResolvedValueOnce({ status: 'PENDING' }).mockResolvedValue({ status: 'UP_TO_DATE' })
  render(<LoginStatus loadKey="k" load={load} changed />)
  expect(await screen.findByText('The login is being updated…')).toBeDefined()
  await act(() => vi.advanceTimersByTimeAsync(2000))
  expect(await screen.findByText('The login is up to date.')).toBeDefined()
  await act(() => vi.advanceTimersByTimeAsync(10_000))
  expect(load).toHaveBeenCalledTimes(2)
  vi.useRealTimers()
})

test('LoginStatus says why it failed, and only some may try again', async () => {
  const failed = { status: 'FAILED' as const, error: 'The email is taken' }
  const load = vi.fn().mockResolvedValue(failed)
  const { rerender } = render(<LoginStatus loadKey="k" load={load} changed={false} />)
  expect((await screen.findByRole('alert')).textContent).toBe('The login is not updated. The email is taken.')

  const retry = vi.fn().mockResolvedValue(undefined)
  rerender(<LoginStatus loadKey="k" load={load} retry={retry} changed={false} />)
  load.mockResolvedValue({ status: 'UP_TO_DATE' })
  await userEvent.click(screen.getByRole('button', { name: 'Try again' }))
  expect(retry).toHaveBeenCalledOnce()
  await waitFor(() => expect(screen.queryByRole('alert')).toBeNull())
  expect(screen.queryByRole('status')).toBeNull() // nothing was changed here
})
