import { Link } from 'react-router-dom'
import { CircleAlert, Mail } from 'lucide-react'
import { Button, Input } from '../components'
import { useAuth } from '../context/AuthContext.jsx'
import AuthLayout from '../layout/AuthLayout.jsx'
import { useForm } from '../lib/useForm.js'
import PasswordInput from './PasswordInput.jsx'

const validate = ({ email, password }) => ({
  ...(!email.trim() && { email: 'Enter your email' }),
  ...(!password && { password: 'Enter your password' }),
})

export default function LoginPage() {
  const { login } = useAuth()
  const form = useForm({ email: '', password: '' }, validate, login)

  return (
    <AuthLayout title="Welcome back" subtitle="Log in to continue to your dashboard.">
      <form onSubmit={form.submit} noValidate>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <Input label="Email" type="email" icon={Mail} autoComplete="email" placeholder="you@example.com" {...form.field('email')} />
        <PasswordInput label="Password" autoComplete="current-password" {...form.field('password')} />
        <Button type="submit" className="btn-block" loading={form.submitting}>
          Log in
        </Button>
      </form>
      <p className="auth-switch">
        New patient? <Link to="/register">Create an account</Link>
      </p>
    </AuthLayout>
  )
}
