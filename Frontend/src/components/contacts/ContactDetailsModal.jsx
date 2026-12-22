import Modal from '../common/Modal'

export default function ContactDetailsModal({ contact, onClose }) {
  return (
    <Modal title={`${contact.firstName} ${contact.lastName}`} onClose={onClose}>
      <dl className="details">
        <dt>Title</dt>
        <dd>{contact.title ?? '—'}</dd>
        <dt>Email addresses</dt>
        <dd>
          {contact.emails.length === 0 ? (
            '—'
          ) : (
            <ul>
              {contact.emails.map((email) => (
                <li key={email.id}>
                  {email.label}: {email.email}
                </li>
              ))}
            </ul>
          )}
        </dd>
        <dt>Phone numbers</dt>
        <dd>
          {contact.phoneNumbers.length === 0 ? (
            '—'
          ) : (
            <ul>
              {contact.phoneNumbers.map((phone) => (
                <li key={phone.id}>
                  {phone.label}: {phone.phoneNumber}
                </li>
              ))}
            </ul>
          )}
        </dd>
      </dl>
      <div className="modal-actions">
        <button type="button" className="btn" onClick={onClose}>
          Close
        </button>
      </div>
    </Modal>
  )
}
