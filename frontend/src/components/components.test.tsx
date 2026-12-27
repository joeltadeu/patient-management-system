import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test, vi } from 'vitest'
import { doctor, mockApi, page } from '../test/helpers'
import { DeleteButton } from './DeleteButton'
import { DoctorNumber } from './DoctorNumber'
import { DoctorSelect } from './DoctorSelect'
import { FilterBar } from './FilterBar'
import { Form } from './Form'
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

test('DoctorNumber shows whose number it is', async () => {
  mockApi({
    'GET /v1/doctors/3': doctor,
    'GET /v1/doctors/4': { status: 404, body: { description: 'Doctor with Id 4 was not found' } },
  })
  render(<DoctorNumber />)
  const input = screen.getByLabelText(/^Doctor number/)
  await userEvent.type(input, '3')
  expect(await screen.findByText('Dr. Mary Byrne, Cardiology')).toBeDefined()
  await userEvent.clear(input)
  await userEvent.type(input, '4')
  expect(await screen.findByText('Doctor with Id 4 was not found')).toBeDefined()
})

test('DoctorSelect keeps a chosen doctor that is not in the list', async () => {
  mockApi({ 'GET /v1/doctors': page([doctor]) })
  render(<DoctorSelect chosen={{ id: 99, name: 'Dr. Old' }} />)
  expect(await screen.findByLabelText('Doctor')).toHaveProperty('value', '99')
  expect(screen.getByRole('option', { name: 'Dr. Mary Byrne, Cardiology' })).toBeDefined()
})

test('DoctorSelect shows an error', async () => {
  mockApi({ 'GET /v1/doctors': { status: 503, body: { description: 'Doctors are away' } } })
  render(<DoctorSelect />)
  expect(await screen.findByRole('alert')).toHaveProperty('textContent', 'Doctors are awayTry again')
})
