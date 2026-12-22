import { useState } from 'react'
import { createContact, updateContact } from '../../api/contactsApi'
import useApiSubmit from '../../hooks/useApiSubmit'
import useFormFields from '../../hooks/useFormFields'
import FormField from '../common/FormField'
import Modal from '../common/Modal'

const EMAIL_LABELS = ['Work', 'Personal', 'Other']
const PHONE_LABELS = ['Work', 'Home', 'Personal', 'Other']

function LabeledRows({ title, addLabel, name, valueKey, type, labels, rows, setRows, fieldErrors }) {
  const update = (index, patch) =>
    setRows(rows.map((row, i) => (i === index ? { ...row, ...patch } : row)))
  const remove = (index) => setRows(rows.filter((_, i) => i !== index))
  const add = () => setRows([...rows, { label: labels[0], [valueKey]: '' }])

  return (
    <fieldset className="rows">
      <legend>{title}</legend>
      {rows.map((row, index) => {
        const error = fieldErrors[`${name}[${index}].label`] ?? fieldErrors[`${name}[${index}].${valueKey}`]
        return (
          <div className="row-item" key={index}>
            <select
              aria-label={`${title} label ${index + 1}`}
              value={row.label}
              onChange={(event) => update(index, { label: event.target.value })}
            >
              {labels.map((label) => (
                <option key={label}>{label}</option>
              ))}
            </select>
            <input
              aria-label={`${title} ${index + 1}`}
              type={type}
              required
              value={row[valueKey]}
              onChange={(event) => update(index, { [valueKey]: event.target.value })}
            />
            <button type="button" className="btn-link danger" onClick={() => remove(index)}>
              Remove
            </button>
            {error && (
              <p className="field-error" role="alert">
                {error}
              </p>
            )}
          </div>
        )
      })}
      {fieldErrors[name] && (
        <p className="field-error" role="alert">
          {fieldErrors[name]}
        </p>
      )}
      <button type="button" className="btn-link" onClick={add}>
        + Add {addLabel}
      </button>
    </fieldset>
  )
}

export default function ContactFormModal({ contact, onClose, onSaved }) {
  const [fields, handleChange] = useFormFields({
    firstName: contact?.firstName ?? '',
    lastName: contact?.lastName ?? '',
    title: contact?.title ?? '',
  })
  const [emails, setEmails] = useState(
    () => contact?.emails.map(({ label, email }) => ({ label, email })) ?? [],
  )
  const [phones, setPhones] = useState(
    () => contact?.phoneNumbers.map(({ label, phoneNumber }) => ({ label, phoneNumber })) ?? [],
  )

  const [status, submit] = useApiSubmit(async () => {
    const payload = { ...fields, emails, phoneNumbers: phones }
    if (contact) {
      await updateContact(contact.id, payload)
    } else {
      await createContact(payload)
    }
    onSaved()
  })

  return (
    <Modal title={contact ? 'Edit contact' : 'New contact'} onClose={onClose}>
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
          label="Title"
          name="title"
          value={fields.title}
          onChange={handleChange}
          error={status.fieldErrors.title}
        />
        <LabeledRows
          title="Email addresses"
          addLabel="email"
          name="emails"
          valueKey="email"
          type="email"
          labels={EMAIL_LABELS}
          rows={emails}
          setRows={setEmails}
          fieldErrors={status.fieldErrors}
        />
        <LabeledRows
          title="Phone numbers"
          addLabel="phone number"
          name="phoneNumbers"
          valueKey="phoneNumber"
          type="tel"
          labels={PHONE_LABELS}
          rows={phones}
          setRows={setPhones}
          fieldErrors={status.fieldErrors}
        />
        <div className="modal-actions">
          <button type="button" className="btn" onClick={onClose}>
            Cancel
          </button>
          <button type="submit" className="btn btn-primary" disabled={status.submitting}>
            {status.submitting ? 'Saving…' : 'Save'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
