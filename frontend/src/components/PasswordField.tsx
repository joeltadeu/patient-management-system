import { PASSWORD_HINT, PASSWORD_PATTERN } from '../constants'
import { Field } from './Field'

/** A password for a new login. */
export function PasswordField({ name, label }: { name: string; label: string }) {
  return (
    <Field label={label} hint={PASSWORD_HINT}>
      <input
        type="password"
        name={name}
        autoComplete="new-password"
        pattern={PASSWORD_PATTERN}
        title={PASSWORD_HINT}
        required
      />
    </Field>
  )
}
