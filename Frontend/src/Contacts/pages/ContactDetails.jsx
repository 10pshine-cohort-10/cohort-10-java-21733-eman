export default function ContactDetails({ contact }) {
  return (
    <dl className="details">
      <dt>Name</dt>
      <dd>
        {contact.firstName} {contact.lastName}
      </dd>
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
  )
}
