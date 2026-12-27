import { Link } from 'react-router'
import { listPatients } from '../api/patients'
import { Field } from '../components/Field'
import { FilterBar } from '../components/FilterBar'
import { PagedList } from '../components/PagedList'
import { day, fullName } from '../format'
import { useFilters } from '../hooks/useFilters'

const FILTERS = ['firstName', 'lastName', 'email'] as const

export function Patients() {
  const { values, page, paging, apply, setPage } = useFilters(FILTERS)
  const filters = { ...values, ...paging }

  return (
    <main className="page">
      <div className="title-row">
        <h1>Patients</h1>
        <Link to="/patients/new" className="button">
          Add a patient
        </Link>
      </div>
      <FilterBar key={JSON.stringify(values)} apply={apply}>
        <Field label="First name">
          <input name="firstName" defaultValue={values.firstName} />
        </Field>
        <Field label="Last name">
          <input name="lastName" defaultValue={values.lastName} />
        </Field>
        <Field label="Email">
          <input name="email" defaultValue={values.email} />
        </Field>
      </FilterBar>
      <PagedList
        loadKey={`patients ${JSON.stringify(filters)}`}
        load={() => listPatients(filters)}
        page={page}
        onPage={setPage}
        empty="No patients found."
      >
        {(patient) => (
          <>
            <div>
              <h2>
                <Link to={`/patients/${patient.id}`}>{fullName(patient)}</Link>
              </h2>
              <p>Born on {day(patient.dateOfBirth)}</p>
              <p className="meta">
                {patient.email}, {patient.address}
              </p>
            </div>
            <Link to={`/patients/${patient.id}/appointments`}>Appointments</Link>
          </>
        )}
      </PagedList>
    </main>
  )
}
