import { Link } from 'react-router-dom'
import { Calendar, CircleAlert, Mail, Phone, User } from 'lucide-react'
import { Button, Input, useToast } from '../components'
import { useAuth } from '../context/AuthContext.jsx'
import AuthLayout from '../layout/AuthLayout.jsx'
import { todayIso } from '../lib/format.js'
import { useForm } from '../lib/useForm.js'
import PasswordInput from './PasswordInput.jsx'

const EMPTY = { fullName: '', email: '', phone: '', dateOfBirth: '', password: '' }

// The same rules are enforced by the backend (AuthDtos.RegisterRequest)
function validate({ fullName, email, phone, dateOfBirth, password }) {
  const errors = {}
  if (!fullName.trim()) errors.fullName = 'Enter your full name'
  if (!/^\S+@\S+\.\S+$/.test(email.trim())) errors.email = 'Enter a valid email'
  if (!/^\+?[0-9 ]{7,15}$/.test(phone.trim())) errors.phone = 'Enter a valid phone number'
  if (!dateOfBirth) errors.dateOfBirth = 'Enter your date of birth'
  else if (dateOfBirth >= todayIso()) errors.dateOfBirth = 'Date of birth must be in the past'
  if (password.length < 8) errors.password = 'Use at least 8 characters'
  return errors
}

export default function RegisterPage() {
  const { register } = useAuth()
  const toast = useToast()
  const form = useForm(EMPTY, validate, async (values) => {
    await register({ ...values, email: values.email.trim(), phone: values.phone.trim() })
    toast.success('Your account is ready')
  })

  return (
    <AuthLayout title="Create your account" subtitle="For patients. Staff accounts are set up by the hospital.">
      <form onSubmit={form.submit} noValidate>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <Input label="Full name" icon={User} autoComplete="name" {...form.field('fullName')} />
        <Input label="Email" type="email" icon={Mail} autoComplete="email" {...form.field('email')} />
        <div className="form-row">
          <Input label="Phone" type="tel" icon={Phone} autoComplete="tel" {...form.field('phone')} />
          <Input label="Date of birth" type="date" icon={Calendar} max={todayIso()} autoComplete="bday" {...form.field('dateOfBirth')} />
        </div>
        <PasswordInput label="Password" autoComplete="new-password" hint="At least 8 characters" {...form.field('password')} />
        <Button type="submit" className="btn-block" loading={form.submitting}>
          Create account
        </Button>
      </form>
      <p className="auth-switch">
        Already registered? <Link to="/login">Log in</Link>
      </p>
    </AuthLayout>
  )
}
