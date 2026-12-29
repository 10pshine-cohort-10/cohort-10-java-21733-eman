import { Fragment } from 'react'
import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../../context/useAuth'

export default function ProtectedRoute() {
  const { token } = useAuth()

  if (!token) {
    return <Navigate to="/login" replace />
  }

  // Keying by session remounts every protected view when the account changes,
  // so drafts and data from a previous session never survive into the next one.
  return (
    <Fragment key={token}>
      <Outlet />
    </Fragment>
  )
}
