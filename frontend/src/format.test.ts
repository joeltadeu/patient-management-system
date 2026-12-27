import { expect, test } from 'vitest'
import { dateTime, day, doctorName, fullName, localNow, patientName } from './format'
import { appointment } from './test/helpers'

test('shows server times as they come', () => {
  expect(dateTime('2099-05-04T10:30:00')).toMatch(/Monday.*4 May 2099.*10:30/)
  expect(day('1980-01-31')).toBe('31 January 1980')
})

test('gives the local time to a date input', () => {
  expect(localNow(new Date(2026, 0, 2, 3, 4))).toBe('2026-01-02T03:04')
})

test('names people, or numbers them when their service is down', () => {
  expect(fullName({ firstName: 'John', lastName: 'Doe' })).toBe('John Doe')
  expect(doctorName(appointment)).toBe('Dr. Mary Byrne')
  expect(patientName(appointment)).toBe('John Doe')
  const degraded = { ...appointment, doctor: undefined, doctorId: 3, patient: undefined, patientId: 7 }
  expect(doctorName(degraded)).toBe('Doctor 3')
  expect(patientName(degraded)).toBe('Patient 7')
})
