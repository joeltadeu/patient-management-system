import { useEffect } from 'react'
import type { ReactNode } from 'react'
import { Link, Navigate, Route, Routes, useLocation, useParams } from 'react-router'
import { Header } from './components/Header'
import { AppointmentDetails } from './pages/AppointmentDetails'
import { AppointmentForm } from './pages/AppointmentForm'
import { Appointments } from './pages/Appointments'
import { DoctorDetails, NewDoctor } from './pages/DoctorDetails'
import { Doctors } from './pages/Doctors'
import { Login } from './pages/Login'
import { Logins } from './pages/Logins'
import { NewPatient, PatientDetails } from './pages/PatientDetails'
import { Patients } from './pages/Patients'
import { Private } from './session/Private'
import { useSession } from './session/SessionProvider'

export function App() {
  const { pathname } = useLocation()
  useEffect(() => {
    window.scrollTo(0, 0) // returns a promise in new browsers, so it must not be the effect's result
  }, [pathname])
  return (
    <>
      <Header />
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/" element={<Everyone><Start /></Everyone>} />
        <Route path="/profile" element={<Owner><Profile /></Owner>} />
        <Route path="/appointments" element={<Booker><MyAppointments /></Booker>} />
        <Route path="/patients/:patientId/appointments" element={<Admin><PatientAppointments /></Admin>} />
        <Route path="/patients/:patientId/appointments/new" element={<Booker><AppointmentForm key="new" /></Booker>} />
        <Route path="/patients/:patientId/appointments/:id" element={<Booker><AppointmentDetails /></Booker>} />
        <Route
          path="/patients/:patientId/appointments/:id/edit"
          element={<Booker><AppointmentForm key="edit" /></Booker>}
        />
        <Route path="/patients" element={<Admin><Patients /></Admin>} />
        <Route path="/patients/new" element={<Admin><NewPatient /></Admin>} />
        <Route path="/patients/:id" element={<Admin><PatientById /></Admin>} />
        <Route path="/doctors" element={<Admin><Doctors /></Admin>} />
        <Route path="/doctors/new" element={<Admin><NewDoctor /></Admin>} />
        <Route path="/doctors/:id" element={<Admin><DoctorById /></Admin>} />
        <Route path="/logins" element={<Admin><Logins /></Admin>} />
        <Route
          path="*"
          element={
            <main className="page narrow">
              <h1>This page does not exist</h1>
              <Link to="/">Go to the start page</Link>
            </main>
          }
        />
      </Routes>
    </>
  )
}

type Children = { children: ReactNode }

const Everyone = ({ children }: Children) => (
  <Private roles={['ROLE_HEALTHCARE_ADMIN', 'ROLE_DOCTOR', 'ROLE_PATIENT']}>{children}</Private>
)
const Admin = ({ children }: Children) => <Private roles={['ROLE_HEALTHCARE_ADMIN']}>{children}</Private>
const Booker = ({ children }: Children) => (
  <Private roles={['ROLE_HEALTHCARE_ADMIN', 'ROLE_PATIENT']}>{children}</Private>
)
const Owner = ({ children }: Children) => <Private roles={['ROLE_DOCTOR', 'ROLE_PATIENT']}>{children}</Private>

/** Doctors cannot read appointments, so they start at their own details. */
function Start() {
  const { session } = useSession()
  return <Navigate to={session?.role === 'ROLE_DOCTOR' ? '/profile' : '/appointments'} replace />
}

function Profile() {
  const session = useSession().session!
  const id = session.domainId!
  return session.role === 'ROLE_DOCTOR' ? <DoctorDetails id={id} /> : <PatientDetails id={id} />
}

function MyAppointments() {
  const session = useSession().session!
  return session.role === 'ROLE_PATIENT' ? (
    <Appointments title="My appointments" patientId={session.domainId} />
  ) : (
    <Appointments title="Appointments" />
  )
}

function PatientAppointments() {
  const { patientId } = useParams()
  return <Appointments title={`Appointments of patient ${patientId}`} patientId={Number(patientId)} />
}

function PatientById() {
  const id = Number(useParams().id)
  return <PatientDetails key={id} id={id} admin />
}

function DoctorById() {
  const id = Number(useParams().id)
  return <DoctorDetails key={id} id={id} admin />
}
