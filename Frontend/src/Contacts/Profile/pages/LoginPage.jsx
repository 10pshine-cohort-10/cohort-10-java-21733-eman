import { Link, useNavigate } from 'react-router-dom'
import FormField from '../../../components/common/FormField'
import { useAuth } from '../../../context/useAuth'
import useApiSubmit from '../../../hooks/useApiSubmit'
import useFormFields from '../../../hooks/useFormFields'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [fields, handleChange] = useFormFields({ identifier: '', password: '' })

  const [status, submit] = useApiSubmit(async () => {
    await login(fields)
    navigate('/contacts', { replace: true })
  })

  return (
    <main className="auth-card">
      <h1>Log in</h1>
      <form onSubmit={submit}>
        {status.message && (
          <p className="alert" role="alert">
            {status.message}
          </p>
        )}
        <FormField
          label="Email or phone number"
          name="identifier"
          autoComplete="username"
          value={fields.identifier}
          onChange={handleChange}
          error={status.fieldErrors.identifier}
          required
        />
        <FormField
          label="Password"
          type="password"
          name="password"
          autoComplete="current-password"
          value={fields.password}
          onChange={handleChange}
          error={status.fieldErrors.password}
          required
        />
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
