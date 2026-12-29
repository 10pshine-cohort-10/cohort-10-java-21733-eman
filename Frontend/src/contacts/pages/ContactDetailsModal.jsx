import Modal from '../../components/common/Modal.jsx'
import ContactDetails from './ContactDetails.jsx'

export default function ContactDetailsModal({ contact, onClose }) {
  return (
    <Modal title="Contact details" onClose={onClose}>
      <ContactDetails contact={contact} />
      <div className="modal-actions">
        <button type="button" className="btn" onClick={onClose}>
          Close
        </button>
      </div>
    </Modal>
  )
}
