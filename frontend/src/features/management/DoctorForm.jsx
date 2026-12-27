import { CircleAlert, Mail, Phone, User } from 'lucide-react'
import { api } from '../../api/client.js'
import { Button, Input, Modal } from '../../components'
import { useForm } from '../../lib/useForm.js'
import PasswordInput from '../../pages/PasswordInput.jsx'

const FORM_ID = 'management-doctor-form'
const EMPTY = {
  fullName: '', email: '', password: '', phone: '', department: '', specialization: '',
  qualification: '', experienceYears: '', consultationFee: '', bio: '',
}

const toValues = (doctor) =>
  doctor
    ? Object.fromEntries(Object.keys(EMPTY).map((key) => [key, String(doctor[key] ?? '')]))
    : EMPTY

// The same rules are enforced by the backend (ManagementDtos.DoctorRequest)
const validate = (isNew) => (v) => {
  const errors = {}
  if (!v.fullName.trim()) errors.fullName = 'Enter the full name'
  if (isNew && !/^\S+@\S+\.\S+$/.test(v.email.trim())) errors.email = 'Enter a valid email'
  if (isNew && v.password.length < 8) errors.password = 'Use at least 8 characters'
  if (!/^\+?[0-9 ]{7,15}$/.test(v.phone.trim())) errors.phone = 'Enter a valid phone number'
  if (!v.department.trim()) errors.department = 'Enter the department'
  if (!v.specialization.trim()) errors.specialization = 'Enter the specialization'
  if (!/^\d+$/.test(v.experienceYears) || Number(v.experienceYears) > 70) errors.experienceYears = 'Enter 0 to 70 years'
  if (!/^\d{1,6}(\.\d{1,2})?$/.test(v.consultationFee)) errors.consultationFee = 'Enter a valid amount'
  return errors
}

/** Adds a doctor, or edits the one given. The email is the login, so it cannot be changed here. */
export default function DoctorForm({ doctor, departments, onClose, onSaved }) {
  const isNew = !doctor
  const form = useForm(toValues(doctor), validate(isNew), async ({ email, password, ...profile }) => {
    const body = {
      ...profile,
      experienceYears: Number(profile.experienceYears),
      consultationFee: Number(profile.consultationFee),
      fullName: profile.fullName.trim(),
      phone: profile.phone.trim(),
    }
    try {
      const saved = isNew
        ? await api.post('/admin/doctors', { ...body, email: email.trim(), password })
        : await api.put(`/admin/doctors/${doctor.id}`, body)
      onSaved(saved, isNew)
    } catch (error) {
      if (isNew && error.status === 409) error.fieldErrors = { email: error.message }
      throw error
    }
  })
  const close = () => !form.submitting && onClose()

  return (
    <Modal
      open
      title={isNew ? 'Add doctor' : 'Edit doctor'}
      onClose={close}
      footer={
        <>
          <Button variant="secondary" onClick={close} disabled={form.submitting}>
            Cancel
          </Button>
          <Button type="submit" form={FORM_ID} loading={form.submitting}>
            {isNew ? 'Add doctor' : 'Save changes'}
          </Button>
        </>
      }
    >
      <form id={FORM_ID} className="management-form" onSubmit={form.submit} noValidate>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <Input label="Full name" icon={User} maxLength={100} placeholder="Dr. Full Name" {...form.field('fullName')} />
        {isNew ? (
          <>
            <Input label="Email" type="email" icon={Mail} autoComplete="off" maxLength={255} {...form.field('email')} />
            <PasswordInput
              label="First password"
              autoComplete="new-password"
              maxLength={72}
              hint="At least 8 characters. Share it with the doctor privately."
              {...form.field('password')}
            />
          </>
        ) : (
          <Input label="Email" icon={Mail} value={doctor.email} disabled hint="Used to log in, so it cannot be changed." />
        )}
        <div className="form-row">
          <Input label="Phone" type="tel" icon={Phone} {...form.field('phone')} />
          <Input label="Department" list="management-departments" maxLength={100} autoComplete="off" {...form.field('department')} />
        </div>
        <datalist id="management-departments">
          {departments.map((d) => (
            <option key={d} value={d} />
          ))}
        </datalist>
        <div className="form-row">
          <Input label="Specialization" maxLength={100} {...form.field('specialization')} />
          <Input label="Qualification (optional)" maxLength={200} {...form.field('qualification')} />
        </div>
        <div className="form-row">
          <Input label="Years of experience" inputMode="numeric" {...form.field('experienceYears')} />
          <Input label="Consultation fee (₹)" inputMode="decimal" {...form.field('consultationFee')} />
        </div>
        <Input label="About (optional)" as="textarea" maxLength={1000} {...form.field('bio')} />
      </form>
    </Modal>
  )
}
