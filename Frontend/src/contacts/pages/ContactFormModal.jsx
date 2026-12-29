import { useId, useState } from 'react'
import { createContact, getContact, updateContact } from '../../api/contactsApi'
import FieldError from '../../components/common/FieldError'
import FormField from '../../components/common/FormField'
import Modal from '../../components/common/Modal'
import useApiSubmit from '../../hooks/useApiSubmit'
import useFormFields from '../../hooks/useFormFields'
import ContactDetails from './ContactDetails'

const EMAIL_LABELS = ['Work', 'Personal', 'Other']
const PHONE_LABELS = ['Work', 'Home', 'Personal', 'Other']

const toFields = (contact) => ({
  firstName: contact?.firstName ?? '',
  lastName: contact?.lastName ?? '',
  title: contact?.title ?? '',
})
const toEmailRows = (contact) => contact?.emails.map(({ label, email }) => ({ label, email })) ?? []
const toPhoneRows = (contact) =>
  contact?.phoneNumbers.map(({ label, phoneNumber }) => ({ label, phoneNumber })) ?? []

function LabeledRows({ title, addLabel, name, valueKey, type, labels, rows, setRows, fieldErrors }) {
  const baseId = useId()
  const listErrorId = `${baseId}-list-error`

  const update = (index, patch) =>
    setRows(rows.map((row, i) => (i === index ? { ...row, ...patch } : row)))
  const remove = (index) => setRows(rows.filter((_, i) => i !== index))
  const add = () => setRows([...rows, { label: labels[0], [valueKey]: '' }])

  return (
    <fieldset className="rows" aria-describedby={fieldErrors[name] ? listErrorId : undefined}>
      <legend>{title}</legend>
      {rows.map((row, index) => {
        const labelError = fieldErrors[`${name}[${index}].label`]
        const valueError = fieldErrors[`${name}[${index}].${valueKey}`]
        const labelErrorId = `${baseId}-${index}-label-error`
        const valueErrorId = `${baseId}-${index}-value-error`
        const options = labels.includes(row.label) ? labels : [...labels, row.label]

        return (
          <div className="row-item" key={index}>
            <select
              aria-label={`${title} label ${index + 1}`}
              aria-invalid={Boolean(labelError)}
              aria-describedby={labelError ? labelErrorId : undefined}
              value={row.label}
              onChange={(event) => update(index, { label: event.target.value })}
            >
              {options.map((label) => (
                <option key={label}>{label}</option>
              ))}
            </select>
            <input
              aria-label={`${title} ${index + 1}`}
              aria-invalid={Boolean(valueError)}
              aria-describedby={valueError ? valueErrorId : undefined}
              type={type}
              required
              value={row[valueKey]}
              onChange={(event) => update(index, { [valueKey]: event.target.value })}
            />
            <button type="button" className="btn-link danger" onClick={() => remove(index)}>
              Remove
            </button>
            <FieldError id={labelErrorId} message={labelError} />
            <FieldError id={valueErrorId} message={valueError} />
          </div>
        )
      })}
      <FieldError id={listErrorId} message={fieldErrors[name]} />
      <button type="button" className="btn-link" onClick={add}>
        + Add {addLabel}
      </button>
    </fieldset>
  )
}

export default function ContactFormModal({ contact, onClose, onSaved, onStale }) {
  const [fields, handleChange, setFields] = useFormFields(toFields(contact))
  const [emails, setEmails] = useState(() => toEmailRows(contact))
  const [phones, setPhones] = useState(() => toPhoneRows(contact))
  const [revision, setRevision] = useState(contact?.revision)
  const [latest, setLatest] = useState(null)
  const [missing, setMissing] = useState(false)

  // The contact was deleted elsewhere: refresh the list behind the dialog and lock Save.
  const markMissing = () => {
    setMissing(true)
    onStale()
  }

  const [status, submit, clearErrors] = useApiSubmit(async () => {
    const payload = { ...fields, emails, phoneNumbers: phones, revision }
    try {
      if (contact) {
        await updateContact(contact.id, payload)
      } else {
        await createContact(payload)
      }
    } catch (error) {
      const code = error.response?.status
      if (code === 404) {
        markMissing()
      } else if (code === 409) {
        onStale()
        try {
          setLatest((await getContact(contact.id)).data)
        } catch (lookupError) {
          if (lookupError.response?.status === 404) markMissing()
          throw lookupError
        }
      }
      throw error
    }
    onSaved()
  })

  // Any edit makes the previous validation feedback obsolete (row removal also shifts indexes).
  const editFields = (event) => {
    handleChange(event)
    clearErrors()
  }
  const editEmails = (rows) => {
    setEmails(rows)
    clearErrors()
  }
  const editPhones = (rows) => {
    setPhones(rows)
    clearErrors()
  }

  const keepMine = () => {
    setRevision(latest.revision)
    setLatest(null)
    clearErrors()
  }

  const loadLatest = () => {
    setFields(toFields(latest))
    setEmails(toEmailRows(latest))
    setPhones(toPhoneRows(latest))
    setRevision(latest.revision)
    setLatest(null)
    clearErrors()
  }

  return (
    <Modal
      title={contact ? 'Edit contact' : 'New contact'}
      onClose={onClose}
      dismissible={!status.submitting}
    >
      <form onSubmit={submit}>
        {missing && (
          <p className="alert" role="alert">
            This contact no longer exists. Your draft is kept here, but it can&apos;t be saved.
          </p>
        )}
        {status.message && !missing && (
          <p className="alert" role="alert">
            {status.message}
          </p>
        )}
        {latest && (
          <div className="conflict">
              <p>Compare the latest version,
                  then choose how to continue. Overwriting replaces the whole contact with your draft.</p>
            <details>
              <summary>Latest version</summary>
              <ContactDetails contact={latest} />
            </details>
            <div className="modal-actions">
              <button type="button" className="btn" onClick={loadLatest}>
                Use latest version
              </button>
                <button type="button" className="btn" onClick={keepMine}>
                    Overwrite with my version
                </button>
            </div>
          </div>
        )}
        <fieldset className="plain-fieldset" disabled={status.submitting}>
          <FormField
            label="First name"
            name="firstName"
            value={fields.firstName}
            onChange={editFields}
            error={status.fieldErrors.firstName}
            required
          />
          <FormField
            label="Last name"
            name="lastName"
            value={fields.lastName}
            onChange={editFields}
            error={status.fieldErrors.lastName}
            required
          />
          <FormField
            label="Title"
            name="title"
            value={fields.title}
            onChange={editFields}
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
            setRows={editEmails}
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
            setRows={editPhones}
            fieldErrors={status.fieldErrors}
          />
        </fieldset>
        <div className="modal-actions">
          <button type="button" className="btn" onClick={onClose} disabled={status.submitting}>
            Cancel
          </button>
          <button
            type="submit"
            className="btn btn-primary"
            disabled={status.submitting || Boolean(latest) || missing}
          >
            {status.submitting ? 'Saving…' : 'Save'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
