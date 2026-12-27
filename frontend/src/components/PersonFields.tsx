import { Field } from './Field'
import { PasswordField } from './PasswordField'

type Person = { firstName: string; lastName: string; email: string }

/** What doctors and patients have in common. A new person also gets the first password of their login. */
export function PersonFields({ person }: { person?: Person }) {
  return (
    <>
      <div className="columns">
        <Field label="First name">
          <input name="firstName" defaultValue={person?.firstName} maxLength={50} required />
        </Field>
        <Field label="Last name">
          <input name="lastName" defaultValue={person?.lastName} maxLength={50} required />
        </Field>
      </div>
      <Field label="Email" hint={person && 'Changing it does not change the email used to log in'}>
        <input type="email" name="email" defaultValue={person?.email} maxLength={100} required />
      </Field>
      {!person && <PasswordField name="initialPassword" label="First password" />}
    </>
  )
}
