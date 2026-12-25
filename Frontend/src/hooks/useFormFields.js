import { useState } from 'react'

export default function useFormFields(initialValues) {
  const [values, setValues] = useState(initialValues)

  const handleChange = (event) =>
    setValues((current) => ({ ...current, [event.target.name]: event.target.value }))

  return [values, handleChange, setValues]
}
