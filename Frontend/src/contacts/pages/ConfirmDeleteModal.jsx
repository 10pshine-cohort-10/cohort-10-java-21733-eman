import { useState } from 'react'
import { deleteContact } from '../../api/contactsApi'
import Modal from '../../components/common/Modal'
import useApiSubmit from '../../hooks/useApiSubmit'

const STALE_STATUSES = [404, 409]

export default function ConfirmDeleteModal({ contact, onClose, onDeleted, onStale }) {
  const [stale, setStale] = useState(false)

  const [status, submit] = useApiSubmit(async () => {
    try {
      await deleteContact(contact.id, contact.revision)
    } catch (error) {
    if (STALE_STATUSES.includes(error.response?.status)) {
      setStale(true)
      onStale()
    }
    throw error
  }
    onDeleted()
  })

  return (
    <Modal title="Delete contact" onClose={onClose} dismissible={!status.submitting}>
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
          <button type="button" className="btn" onClick={onClose} disabled={status.submitting}>
            Cancel
          </button>
          <button type="submit" className="btn btn-danger" disabled={status.submitting || stale}>
            {status.submitting ? 'Deleting…' : 'Delete'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
