import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Calendar, CircleAlert, HeartPulse, Stethoscope } from 'lucide-react'
import { api } from '../../api/client.js'
import { Button, Card, Input, useToast } from '../../components'
import { formatDate, formatMoney, formatTime, todayIso } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'
import SlotPicker from './SlotPicker.jsx'

const find = (list, id) => list.find((item) => String(item.id) === id)

// The same rules are enforced by the backend (BookingDtos.BookingRequest)
function validate({ doctorId, date, startTime, reason }) {
  const errors = {}
  if (!doctorId) errors.doctorId = 'Choose a doctor'
  if (!date) errors.date = 'Choose a date'
  else if (date < todayIso()) errors.date = 'Choose today or a later date'
  else if (doctorId && !startTime) errors.startTime = 'Choose a time'
  if (!reason.trim()) errors.reason = 'Tell the doctor why you are visiting'
  return errors
}

export default function BookingForm({ doctors, treatments, doctorId, treatmentId }) {
  const navigate = useNavigate()
  const toast = useToast()
  const [slotsVersion, setSlotsVersion] = useState(0)

  const initial = {
    // Ignore an unknown ID in the page address
    doctorId: find(doctors, doctorId) ? doctorId : '',
    treatmentId: find(treatments, treatmentId) ? treatmentId : '',
    date: '',
    startTime: '',
    reason: '',
  }
  const form = useForm(initial, validate, async (values) => {
    try {
      const booking = await api.post('/patient/appointments', {
        ...values,
        treatmentId: values.treatmentId || null,
        reason: values.reason.trim(),
      })
      toast.success(`Booked with ${booking.doctorName} on ${formatDate(booking.date)} at ${formatTime(booking.startTime)}`)
      navigate('/patient')
    } catch (error) {
      if (error.status === 409) {
        // The time is gone: show the current free times
        form.setValues((v) => ({ ...v, startTime: '' }))
        setSlotsVersion((n) => n + 1)
      }
      throw error
    }
  })

  const { values } = form
  const doctor = find(doctors, values.doctorId)
  const treatment = find(treatments, values.treatmentId)
  const doctorOptions = treatment ? doctors.filter((d) => d.department === treatment.department) : doctors
  const treatmentOptions = doctor ? treatments.filter((t) => t.department === doctor.department) : treatments

  // A new doctor or date makes the chosen time meaningless
  const fieldThatClearsTime = (name) => {
    const field = form.field(name)
    return {
      ...field,
      onChange: (e) => {
        field.onChange(e)
        form.setValues((v) => ({ ...v, startTime: '' }))
      },
    }
  }

  const time = form.field('startTime')
  const canPickTime = doctor && values.date >= todayIso()

  return (
    <form className="booking-layout" onSubmit={form.submit} noValidate>
      <Card title="Visit details">
        <div className="booking-fields">
          <Input
            label="Treatment"
            as="select"
            icon={HeartPulse}
            hint={doctor && 'Showing treatments this doctor offers.'}
            {...form.field('treatmentId')}
          >
            <option value="">Consultation only</option>
            {treatmentOptions.map((t) => (
              <option key={t.id} value={t.id}>
                {t.name} ({t.department})
              </option>
            ))}
          </Input>
          <Input
            label="Doctor"
            as="select"
            icon={Stethoscope}
            hint={treatment && `Showing ${treatment.department} doctors. Choose "Consultation only" to see everyone.`}
            {...fieldThatClearsTime('doctorId')}
          >
            <option value="">Choose a doctor</option>
            {doctorOptions.map((d) => (
              <option key={d.id} value={d.id}>
                {d.fullName} ({d.specialization})
              </option>
            ))}
          </Input>
          <Input label="Date" type="date" icon={Calendar} min={todayIso()} {...fieldThatClearsTime('date')} />

          <fieldset className="booking-times">
            <legend>Time</legend>
            {canPickTime ? (
              <SlotPicker
                key={`${doctor.id}-${values.date}-${slotsVersion}`}
                doctorId={doctor.id}
                date={values.date}
                value={values.startTime}
                onChange={time.onChange}
              />
            ) : (
              <p className="booking-muted">Choose a doctor and a date to see free times.</p>
            )}
            {time.error && (
              <p className="booking-error" role="alert">
                {time.error}
              </p>
            )}
          </fieldset>

          <Input
            label="Reason for visit"
            as="textarea"
            maxLength={255}
            placeholder="For example: rash on both arms for a week"
            {...form.field('reason')}
          />
        </div>
      </Card>

      <Card title="Summary" className="booking-summary">
        <dl>
          <div>
            <dt>Doctor</dt>
            <dd>{doctor?.fullName ?? 'Not chosen'}</dd>
          </div>
          <div>
            <dt>Visit</dt>
            <dd>{treatment?.name ?? 'Consultation'}</dd>
          </div>
          <div>
            <dt>Date</dt>
            <dd>{values.date ? formatDate(values.date) : 'Not chosen'}</dd>
          </div>
          <div>
            <dt>Time</dt>
            <dd>{values.startTime ? formatTime(values.startTime) : 'Not chosen'}</dd>
          </div>
          <div className="booking-total">
            <dt>To pay</dt>
            <dd>{treatment || doctor ? formatMoney(treatment?.price ?? doctor.consultationFee) : '–'}</dd>
          </div>
        </dl>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <Button type="submit" className="btn-block" loading={form.submitting}>
          Book appointment
        </Button>
        <p className="booking-muted">You can pay later from the Payments page.</p>
      </Card>
    </form>
  )
}
