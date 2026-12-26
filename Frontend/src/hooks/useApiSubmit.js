import { useRef, useState } from 'react'
import { getApiError } from '../api/errors'

const IDLE = { submitting: false, message: '', fieldErrors: {} }

export default function useApiSubmit(action) {
  const [status, setStatus] = useState(IDLE)
  const editsRef = useRef(0)

  const submit = async (event) => {
    event.preventDefault()
    const editsAtStart = editsRef.current
    setStatus({ ...IDLE, submitting: true })
    try {
      await action()
      setStatus(IDLE)
    } catch (error) {
      const apiError = getApiError(error)
      // Validation feedback about values the user has since changed is obsolete: drop it.
      const obsolete = editsRef.current !== editsAtStart && Object.keys(apiError.fieldErrors).length > 0
      setStatus(obsolete ? IDLE : { ...IDLE, ...apiError })
    }
  }

  // Drops stale feedback (e.g. when the user edits a field) without touching an active request.
  const clearErrors = () => {
    editsRef.current += 1
    setStatus((current) => ({ ...current, message: '', fieldErrors: {} }))
  }

  return [status, submit, clearErrors]
}
