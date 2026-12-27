import { useNavigate, useSearchParams } from 'react-router'
import { login } from '../api/auth'
import { Field } from '../components/Field'
import { Form } from '../components/Form'
import { Notice } from '../components/Notice'
import { useSession } from '../session/SessionProvider'

/** Only a path of this site: //other.site would leave it. */
const isLocalPath = (path: string | null): path is string => path !== null && /^\/(?![/\\])/.test(path)

export function Login() {
  const { setSession } = useSession()
  const navigate = useNavigate()
  const next = useSearchParams()[0].get('next')

  return (
    <main className="page narrow">
      <h1>Log in</h1>
      {next && next !== '/' && <Notice>Log in to continue.</Notice>}
      <Form
        submit="Log in"
        onSubmit={async ({ email, password }) => {
          setSession(await login(email, password))
          navigate(isLocalPath(next) ? next : '/', { replace: true })
        }}
      >
        <Field label="Email">
          <input type="email" name="email" autoComplete="email" required />
        </Field>
        <Field label="Password">
          <input type="password" name="password" autoComplete="current-password" required />
        </Field>
      </Form>
    </main>
  )
}
