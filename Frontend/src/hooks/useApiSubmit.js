import { useState } from 'react'
import { getApiError } from '../api/errors'

const IDLE = { submitting: false, message: '', fieldErrors: {} }

export default function useApiSubmit(action) {
  const [status, setStatus] = useState(IDLE)

  const submit = async (event) => {
    event.preventDefault()
    setStatus({ ...IDLE, submitting: true })
    try {
      await action()
      setStatus(IDLE)
    } catch (error) {
      setStatus({ ...IDLE, ...getApiError(error) })
    }
  }

  // Drops stale feedback (e.g. when the user edits a field) without touching an active request.
  const clearErrors = () => setStatus((current) => ({ ...current, message: '', fieldErrors: {} }))

  return [status, submit, clearErrors]
}
