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

  const reset = () => setStatus(IDLE)

  return [status, submit, reset]
}
