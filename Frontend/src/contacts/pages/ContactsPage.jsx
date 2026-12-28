import { useEffect, useState } from 'react'
import { getContacts } from '../../api/contactsApi'
import { getApiError } from '../../api/errors'
import ConfirmDeleteModal from './ConfirmDeleteModal'
import ContactDetailsModal from './ContactDetailsModal'
import ContactFormModal from './ContactFormModal'

const PAGE_SIZE = 10
const EMPTY_PAGE = { content: [], totalPages: 0, totalElements: 0 }

export default function ContactsPage() {
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [reloadKey, setReloadKey] = useState(0)
  const [result, setResult] = useState({ key: '', data: EMPTY_PAGE, error: '' })
  const [modal, setModal] = useState(null)

  const requestKey = `${search}|${page}|${reloadKey}`
  const loading = result.key !== requestKey
  const { data, error } = result

  useEffect(() => {
    const timer = setTimeout(() => {
      const next = searchInput.trim()
      if (next === search) return
      setSearch(next)
      setPage(0)
    }, 300)
    return () => clearTimeout(timer)
  }, [searchInput, search])

  useEffect(() => {
    let ignore = false
    getContacts({ search, page, size: PAGE_SIZE })
      .then((response) => {
        if (ignore) return
        const { totalPages } = response.data
        if (page > 0 && page >= totalPages) {
          // The current page no longer exists (e.g. its last contact was removed): step back.
          setPage(Math.max(totalPages - 1, 0))
        } else {
          setResult({ key: requestKey, data: response.data, error: '' })
        }
      })
      .catch((err) => {
        if (!ignore) setResult({ key: requestKey, data: EMPTY_PAGE, error: getApiError(err).message })
      })
    return () => {
      ignore = true
    }
  }, [search, page, requestKey])

  const closeModal = () => setModal(null)

  const reload = () => setReloadKey((key) => key + 1)

  const handleChanged = () => {
    closeModal()
    reload()
  }

  return (
    <section>
      <div className="toolbar">
        <input
          type="search"
          aria-label="Search contacts"
          placeholder="Search by first or last name"
          value={searchInput}
          onChange={(event) => setSearchInput(event.target.value)}
        />
        <button type="button" className="btn btn-primary" onClick={() => setModal({ type: 'create' })}>
          Add contact
        </button>
      </div>

      {error && (
        <p className="alert" role="alert">
          {error}
        </p>
      )}

      <div className="card table-wrap" aria-busy={loading}>
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th>Title</th>
              <th>Email</th>
              <th>Phone</th>
              <th aria-label="Actions" />
            </tr>
          </thead>
          <tbody>
            {data.content.map((contact) => (
              <tr key={contact.id}>
                <td>
                  <button
                    type="button"
                    className="btn-link"
                    onClick={() => setModal({ type: 'view', contact })}
                  >
                    {contact.firstName} {contact.lastName}
                  </button>
                </td>
                <td>{contact.title ?? '—'}</td>
                <td>{contact.emails[0]?.email ?? '—'}</td>
                <td>{contact.phoneNumbers[0]?.phoneNumber ?? '—'}</td>
                <td className="actions">
                  <button
                    type="button"
                    className="btn-link"
                    onClick={() => setModal({ type: 'edit', contact })}
                  >
                    Edit
                  </button>
                  <button
                    type="button"
                    className="btn-link danger"
                    onClick={() => setModal({ type: 'delete', contact })}
                  >
                    Delete
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {!loading && !error && data.content.length === 0 && (
          <p className="empty">{search ? 'No contacts match your search.' : 'No contacts yet.'}</p>
        )}
        {loading && <p className="empty">Loading…</p>}
      </div>

      <div className="pagination">
        <button type="button" className="btn" disabled={page === 0} onClick={() => setPage(page - 1)}>
          Previous
        </button>
        <span>
          Page {page + 1} of {Math.max(data.totalPages, 1)} · {data.totalElements} contacts
        </span>
        <button
          type="button"
          className="btn"
          disabled={page + 1 >= data.totalPages}
          onClick={() => setPage(page + 1)}
        >
          Next
        </button>
      </div>

      {modal?.type === 'view' && <ContactDetailsModal contact={modal.contact} onClose={closeModal} />}
      {(modal?.type === 'create' || modal?.type === 'edit') && (
        <ContactFormModal
          contact={modal.contact}
          onClose={closeModal}
          onSaved={handleChanged}
          onStale={reload}
        />
      )}
      {modal?.type === 'delete' && (
        <ConfirmDeleteModal contact={modal.contact} onClose={closeModal} onDeleted={handleChanged}
          onStale={reload} />
      )}
    </section>
  )
}
