import { Link, useNavigate } from 'react-router-dom'
import FormField from '../../components/common/FormField'
import { useAuth } from '../../context/useAuth'
import useApiSubmit from '../../hooks/useApiSubmit'
import useFormFields from '../../hooks/useFormFields'
import useIsMounted from '../../hooks/useIsMounted'

export default function RegisterPage() {
    const { register } = useAuth()
    const navigate = useNavigate()
    const isMounted = useIsMounted()
    const [fields, handleChange] = useFormFields({
        firstName: '',
        lastName: '',
        email: '',
        phoneNumber: '',
        password: '',
    })

    const [status, submit, clearErrors] = useApiSubmit(async () => {
        const details = Object.fromEntries(
            Object.entries(fields).filter(([, value]) => value.trim() !== ''),
        )
        try {
            await register(details)
        } catch (error) {
            if (error.request && !error.response) {
                throw new Error('We could not confirm your registration. If it went through, log in with the same details.',
                {
                    cause:error
                }

            ,
            )}
            throw error
        }
        if (isMounted.current) navigate('/contacts', { replace: true })
    })

    const handleEdit = (event) => {
        handleChange(event)
        clearErrors()
    }

    return (
        <main className="auth-card">
            <h1>Create account</h1>
            <form onSubmit={submit}>
                {status.message && (
                    <p className="alert" role="alert">
                        {status.message}
                    </p>
                )}
                <fieldset className="plain-fieldset" disabled={status.submitting}>
                    <FormField
                        label="First name"
                        name="firstName"
                        value={fields.firstName}
                        onChange={handleEdit}
                        error={status.fieldErrors.firstName}
                        required
                    />
                    <FormField
                        label="Last name"
                        name="lastName"
                        value={fields.lastName}
                        onChange={handleEdit}
                        error={status.fieldErrors.lastName}
                        required
                    />
                    <FormField
                        label="Email"
                        type="email"
                        name="email"
                        autoComplete="email"
                        value={fields.email}
                        onChange={handleEdit}
                        error={status.fieldErrors.email}
                    />
                    <FormField
                        label="Phone number"
                        type="tel"
                        name="phoneNumber"
                        autoComplete="tel"
                        value={fields.phoneNumber}
                        onChange={handleEdit}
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
                        onChange={handleEdit}
                        error={status.fieldErrors.password}
                        required
                    />
                </fieldset>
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