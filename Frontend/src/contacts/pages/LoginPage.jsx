import { Link, useNavigate } from 'react-router-dom'
import FormField from '../../components/common/FormField'
import { useAuth } from '../../context/useAuth'
import useApiSubmit from '../../hooks/useApiSubmit'
import useFormFields from '../../hooks/useFormFields'
import useIsMounted from '../../hooks/useIsMounted'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const isMounted = useIsMounted()
  const [fields, handleChange] = useFormFields({ identifier: '', password: '' })

  const [status, submit, clearErrors] = useApiSubmit(async () => {
    await login(fields)
    if (isMounted.current) navigate('/contacts', { replace: true })
  })

  const handleEdit = (event) => {
    handleChange(event)
    clearErrors()
  }

  return (
    <main className="auth-card">
      <h1>Log in</h1>
      <form onSubmit={submit}>
        {status.message && (
          <p className="alert" role="alert">
            {status.message}
          </p>
        )}
        <fieldset className="plain-fieldset" disabled={status.submitting}>
          <FormField
              label="Email or phone number"
              name="identifier"
              autoComplete="username"
              value={fields.identifier}
              onChange={handleEdit}
              error={status.fieldErrors.identifier}
              required
          />
          <FormField
              label="Password"
              type="password"
              name="password"
              autoComplete="current-password"
              value={fields.password}
              onChange={handleEdit}
              error={status.fieldErrors.password}
              required
          />
        </fieldset>
        <button type="submit" className="btn btn-primary btn-block" disabled={status.submitting}>
          {status.submitting ? 'Logging in…' : 'Log in'}
        </button>
      </form>
      <p className="auth-switch">
        New here? <Link to="/register">Create an account</Link>
      </p>
    </main>
  )
}
