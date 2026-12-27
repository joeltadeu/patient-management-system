import { api, query } from './client'
import type { Doctor, DoctorFilters, DoctorInput, DoctorName, LoginStatus, Page, Paging, Speciality } from './types'

const PATH = '/v1/doctors'

export const listDoctors = (filters: DoctorFilters & Paging) => api<Page<Doctor>>(`${PATH}?${query(filters)}`)

/** Names only, for patients too. */
export const listDoctorNames = (filters: { search: string } & Paging) =>
  api<Page<DoctorName>>(`${PATH}/names?${query(filters)}`)

export const listSpecialities = () => api<Speciality[]>('/v1/specialities')

export const getDoctor = (id: number) => api<Doctor>(`${PATH}/${id}`)

export const createDoctor = (body: DoctorInput) => api<Doctor>(PATH, { method: 'POST', body })

export const updateDoctor = (id: number, body: DoctorInput) => api<void>(`${PATH}/${id}`, { method: 'PUT', body })

export const getDoctorLogin = (id: number) => api<LoginStatus>(`${PATH}/${id}/login`)

export const retryDoctorLogin = (id: number) => api<void>(`${PATH}/${id}/login/retry`, { method: 'POST' })

export const deleteDoctor = (id: number) => api<void>(`${PATH}/${id}`, { method: 'DELETE' })
