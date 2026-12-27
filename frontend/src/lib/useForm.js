import { useState } from 'react'

/**
 * Small form helper.
 * validate(values) returns { field: message }; onSubmit(values) may throw an ApiError,
 * whose fieldErrors are shown next to the fields.
 *
 * const form = useForm({ email: '' }, validate, onSubmit)
 * <form onSubmit={form.submit} noValidate><Input label="Email" {...form.field('email')} /></form>
 */
export function useForm(initialValues, validate, onSubmit) {
  const [values, setValues] = useState(initialValues)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const field = (name) => ({
    name,
    value: values[name],
    error: errors[name],
    onChange: (e) => {
      const { value } = e.target
      setValues((v) => ({ ...v, [name]: value }))
      setErrors((current) => ({ ...current, [name]: undefined }))
    },
  })

  const submit = async (e) => {
    e.preventDefault()
    const found = validate(values)
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    setSubmitting(true)
    try {
      await onSubmit(values)
    } catch (error) {
      setErrors(error.fieldErrors ?? {})
      setFormError(error.message)
    } finally {
      setSubmitting(false)
    }
  }

  return { values, setValues, field, submit, formError, submitting }
}
