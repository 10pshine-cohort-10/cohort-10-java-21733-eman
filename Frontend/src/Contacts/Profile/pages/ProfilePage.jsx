import { useEffect, useState } from 'react'
import { getApiError } from '../../../api/errors'
import { getProfile } from '../../../api/userApi'
import ChangePasswordModal from '../../../components/profile/ChangePasswordModal'
import { useAuth } from '../../../context/useAuth'

export default function ProfilePage() {
  const { logout } = useAuth()
  const [result, setResult] = useState({ profile: null, error: '' })
  const [changingPassword, setChangingPassword] = useState(false)
  const [notice, setNotice] = useState('')

  useEffect(() => {
    let ignore = false
    getProfile()
      .then((response) => {
        if (!ignore) setResult({ profile: response.data, error: '' })
      })
      .catch((err) => {
        if (!ignore) setResult({ profile: null, error: getApiError(err).message })
      })
    return () => {
      ignore = true
    }
  }, [])

  const { profile, error } = result

  const openPasswordModal = () => {
    setNotice('')
    setChangingPassword(true)
  }

  const handlePasswordChanged = () => {
    setChangingPassword(false)
    setNotice('Password changed successfully.')
  }

  return (
    <section className="card profile">
      <h1>My profile</h1>
      {error && (
        <p className="alert" role="alert">
          {error}
        </p>
      )}
      {notice && (
        <p className="notice" role="status">
          {notice}
        </p>
      )}
      {!profile && !error && <p>Loading…</p>}
      {profile && (
        <dl className="details">
          <dt>Name</dt>
          <dd>
            {profile.firstName} {profile.lastName}
          </dd>
          <dt>Email</dt>
          <dd>{profile.email ?? '—'}</dd>
          <dt>Phone number</dt>
          <dd>{profile.phoneNumber ?? '—'}</dd>
        </dl>
      )}
      <div className="modal-actions">
        <button type="button" className="btn" onClick={openPasswordModal}>
          Change password
        </button>
        <button type="button" className="btn btn-danger" onClick={logout}>
          Log out
        </button>
      </div>
      {changingPassword && (
        <ChangePasswordModal onClose={() => setChangingPassword(false)} onChanged={handlePasswordChanged} />
      )}
    </section>
  )
}
