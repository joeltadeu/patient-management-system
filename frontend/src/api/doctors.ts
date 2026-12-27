import { api, query } from './client'
import type { Doctor, DoctorFilters, DoctorInput, Page, Paging } from './types'

const PATH = '/v1/doctors'

export const listDoctors = (filters: DoctorFilters & Paging) => api<Page<Doctor>>(`${PATH}?${query(filters)}`)

export const getDoctor = (id: number) => api<Doctor>(`${PATH}/${id}`)

export const createDoctor = (body: DoctorInput) => api<Doctor>(PATH, { method: 'POST', body })

export const updateDoctor = (id: number, body: DoctorInput) => api<void>(`${PATH}/${id}`, { method: 'PUT', body })

export const deleteDoctor = (id: number) => api<void>(`${PATH}/${id}`, { method: 'DELETE' })
