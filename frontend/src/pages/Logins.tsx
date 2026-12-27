import { useState } from 'react'
import { createLogin, disableLogin } from '../api/auth'
import type { Login } from '../api/types'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import { Notice } from '../components/Notice'
import { Options } from '../components/Options'
import { PasswordField } from '../components/PasswordField'
import { ROLES } from '../constants'
import type { Role } from '../session/session'

const { ROLE_DOCTOR, ROLE_PATIENT } = ROLES

/** Adding a doctor or patient already creates a login. This page is for administrators and for exceptions. */
export function Logins() {
  const [created, setCreated] = useState<Login>()
  const [disabled, setDisabled] = useState(false)
  const [role, setRole] = useState<Role>('ROLE_HEALTHCARE_ADMIN')

  return (
    <main className="page wide">
      <h1>Logins</h1>
      <p>A new doctor or patient gets a login by itself. Use this page to add an administrator, or to replace a login.</p>
      <section className="panel">
        <h2>Add a login</h2>
        <Form
          submit="Add login"
          onSubmit={async ({ email, password, domainId }) => {
            setCreated(undefined)
            setCreated(await createLogin({ email, password, role, domainId: domainId ? Number(domainId) : undefined }))
          }}
        >
          <Field label="Role">
            <select value={role} onChange={(e) => setRole(e.target.value as Role)}>
              <Options of={ROLES} />
            </select>
          </Field>
          {role !== 'ROLE_HEALTHCARE_ADMIN' && (
            <Field label={`${ROLES[role]} number`}>
              <input type="number" name="domainId" min={1} required />
            </Field>
          )}
          <Field label="Email">
            <input type="email" name="email" autoComplete="off" required />
          </Field>
          <PasswordField name="password" label="Password" />
        </Form>
        {created && <Notice good>{created.email} can log in now.</Notice>}
      </section>
      <section className="panel">
        <h2>Disable a login</h2>
        <Form
          submit="Disable login"
          onSubmit={async (values) => {
            setDisabled(false)
            await disableLogin(Number(values.number), values.owner as Role)
            setDisabled(true)
          }}
        >
          <div className="columns">
            <Field label="Whose login?">
              <select name="owner">
                <Options of={{ ROLE_DOCTOR, ROLE_PATIENT }} />
              </select>
            </Field>
            <Field label="Doctor or patient number">
              <input type="number" name="number" min={1} required />
            </Field>
          </div>
        </Form>
        {disabled && <Notice good>If that login exists, it can no longer be used.</Notice>}
      </section>
    </main>
  )
}
