import { api, query } from './client'
import type { LoginStatus, Page, Paging, Patient, PatientFilters, PatientInput } from './types'

const PATH = '/v1/patients'

export const listPatients = (filters: PatientFilters & Paging) => api<Page<Patient>>(`${PATH}?${query(filters)}`)

export const getPatient = (id: number) => api<Patient>(`${PATH}/${id}`)

export const createPatient = (body: PatientInput) => api<Patient>(PATH, { method: 'POST', body })

export const updatePatient = (id: number, body: PatientInput) => api<void>(`${PATH}/${id}`, { method: 'PUT', body })

export const getPatientLogin = (id: number) => api<LoginStatus>(`${PATH}/${id}/login`)

export const retryPatientLogin = (id: number) => api<void>(`${PATH}/${id}/login/retry`, { method: 'POST' })

export const deletePatient = (id: number) => api<void>(`${PATH}/${id}`, { method: 'DELETE' })
