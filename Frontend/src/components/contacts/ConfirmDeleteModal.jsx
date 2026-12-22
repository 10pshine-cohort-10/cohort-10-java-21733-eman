import { deleteContact } from '../../api/contactsApi'
import useApiSubmit from '../../hooks/useApiSubmit'
import Modal from '../common/Modal'

export default function ConfirmDeleteModal({ contact, onClose, onDeleted }) {
  const [status, submit] = useApiSubmit(async () => {
    await deleteContact(contact.id)
    onDeleted()
  })

  return (
    <Modal title="Delete contact" onClose={onClose}>
      <form onSubmit={submit}>
        <p>
          Delete{' '}
          <strong>
            {contact.firstName} {contact.lastName}
          </strong>
          ? This cannot be undone.
        </p>
        {status.message && (
          <p className="alert" role="alert">
            {status.message}
          </p>
        )}
        <div className="modal-actions">
          <button type="button" className="btn" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" className="btn btn-danger" disabled={status.submitting}>
            {status.submitting ? 'Deleting…' : 'Delete'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
