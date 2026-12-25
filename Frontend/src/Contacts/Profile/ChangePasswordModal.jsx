import { changePassword } from '../../api/userApi'
import useApiSubmit from '../../hooks/useApiSubmit'
import useFormFields from '../../hooks/useFormFields'
import FormField from '../../components/common/FormField'
import Modal from '../../components/common/Modal'

export default function ChangePasswordModal({ onClose, onChanged }) {
  const [fields, handleChange] = useFormFields({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  })

  const [status, submit] = useApiSubmit(async () => {
    if (fields.newPassword !== fields.confirmPassword) {
      throw new Error('New password and confirmation do not match')
    }
    await changePassword({
      currentPassword: fields.currentPassword,
      newPassword: fields.newPassword,
    })
    onChanged()
  })

  return (
    <Modal title="Change password" onClose={onClose} dismissible={!status.submitting}>
      <form onSubmit={submit}>
        {status.message && (
          <p className="alert" role="alert">
            {status.message}
          </p>
        )}
        <FormField
          label="Current password"
          type="password"
          name="currentPassword"
          autoComplete="current-password"
          value={fields.currentPassword}
          onChange={handleChange}
          error={status.fieldErrors.currentPassword}
          required
        />
        <FormField
          label="New password"
          type="password"
          name="newPassword"
          autoComplete="new-password"
          minLength={6}
          value={fields.newPassword}
          onChange={handleChange}
          error={status.fieldErrors.newPassword}
          required
        />
        <FormField
          label="Confirm new password"
          type="password"
          name="confirmPassword"
          autoComplete="new-password"
          value={fields.confirmPassword}
          onChange={handleChange}
          required
        />
        <div className="modal-actions">
          <button type="button" className="btn" onClick={onClose} disabled={status.submitting}>
            Cancel
          </button>
          <button type="submit" className="btn btn-primary" disabled={status.submitting}>
            {status.submitting ? 'Saving…' : 'Reset password'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
