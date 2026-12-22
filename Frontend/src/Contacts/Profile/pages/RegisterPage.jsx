import { Link, useNavigate } from 'react-router-dom'
import FormField from '../../../components/common/FormField'
import { useAuth } from '../../../context/useAuth'
import useApiSubmit from '../../../hooks/useApiSubmit'
import useFormFields from '../../../hooks/useFormFields'

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [fields, handleChange] = useFormFields({
    firstName: '',
    lastName: '',
    email: '',
    phoneNumber: '',
    password: '',
  })

  const [status, submit] = useApiSubmit(async () => {
    const details = Object.fromEntries(
      Object.entries(fields).filter(([, value]) => value.trim() !== ''),
    )
    await register(details)
    navigate('/contacts', { replace: true })
  })

  return (
    <main className="auth-card">
      <h1>Create account</h1>
      <form onSubmit={submit}>
        {status.message && (
          <p className="alert" role="alert">
            {status.message}
          </p>
        )}
        <FormField
          label="First name"
          name="firstName"
          value={fields.firstName}
          onChange={handleChange}
          error={status.fieldErrors.firstName}
          required
        />
        <FormField
          label="Last name"
          name="lastName"
          value={fields.lastName}
          onChange={handleChange}
          error={status.fieldErrors.lastName}
          required
        />
        <FormField
          label="Email"
          type="email"
          name="email"
          autoComplete="email"
          value={fields.email}
          onChange={handleChange}
          error={status.fieldErrors.email}
        />
        <FormField
          label="Phone number"
          type="tel"
          name="phoneNumber"
          autoComplete="tel"
          value={fields.phoneNumber}
          onChange={handleChange}
          error={status.fieldErrors.phoneNumber}
        />
        <p className="hint">Provide an email, a phone number, or both.</p>
        <FormField
          label="Password"
          type="password"
          name="password"
          autoComplete="new-password"
          minLength={6}
          value={fields.password}
          onChange={handleChange}
          error={status.fieldErrors.password}
          required
        />
        <button type="submit" className="btn btn-primary btn-block" disabled={status.submitting}>
          {status.submitting ? 'Creating account…' : 'Register'}
        </button>
      </form>
      <p className="auth-switch">
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </main>
  )
}
