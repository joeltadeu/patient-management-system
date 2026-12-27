import { Link } from 'react-router'
import { listDoctors } from '../api/doctors'
import { Field } from '../components/Field'
import { FilterBar } from '../components/FilterBar'
import { PagedList } from '../components/PagedList'
import { fullName } from '../format'
import { useFilters } from '../hooks/useFilters'

const FILTERS = ['firstName', 'lastName', 'email', 'speciality'] as const

export function Doctors() {
  const { values, page, paging, apply, setPage } = useFilters(FILTERS)
  const filters = { ...values, ...paging }

  return (
    <main className="page">
      <div className="title-row">
        <h1>Doctors</h1>
        <Link to="/doctors/new" className="button">
          Add a doctor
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
        <Field label="Speciality">
          <input name="speciality" defaultValue={values.speciality} />
        </Field>
      </FilterBar>
      <PagedList
        loadKey={`doctors ${JSON.stringify(filters)}`}
        load={() => listDoctors(filters)}
        page={page}
        onPage={setPage}
        empty="No doctors found."
      >
        {(doctor) => (
          <>
            <div>
              <h2>
                <Link to={`/doctors/${doctor.id}`}>{fullName(doctor)}</Link>
              </h2>
              <p>
                {doctor.speciality}, {doctor.department}
              </p>
              <p className="meta">
                {doctor.email}, {doctor.phone}
              </p>
            </div>
            <span className="meta">Number {doctor.id}</span>
          </>
        )}
      </PagedList>
    </main>
  )
}
