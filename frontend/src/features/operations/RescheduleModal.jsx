import { useState } from 'react'
import { Calendar, CircleAlert } from 'lucide-react'
import { api } from '../../api/client.js'
import { Button, Input, Modal } from '../../components'
import { formatDate, formatTime, todayIso } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'
import FreeTimes from './FreeTimes.jsx'

const FORM_ID = 'operations-reschedule-form'

function validate({ date, startTime }) {
  if (!date) return { date: 'Choose a date' }
  if (date < todayIso()) return { date: 'Choose today or a later date' }
  return startTime ? {} : { startTime: 'Choose a time' }
}

/** onClose(changed) is told whether the list may be out of date. */
export default function RescheduleModal({ appointment, onClose, onSaved }) {
  const [timesVersion, setTimesVersion] = useState(0)
  const form = useForm({ date: '', startTime: '' }, validate, async (values) => {
    try {
      onSaved(await api.put(`/admin/appointments/${appointment.id}/reschedule`, values))
    } catch (error) {
      if (error.status === 409) {
        // The time is gone: show the current free times
        form.setValues((v) => ({ ...v, startTime: '' }))
        setTimesVersion((n) => n + 1)
      }
      throw error
    }
  })
  const close = () => !form.submitting && onClose(Boolean(form.formError))

  const { values } = form
  const date = form.field('date')
  const time = form.field('startTime')

  return (
    <Modal
      open
      title="Reschedule appointment"
      onClose={close}
      footer={
        <>
          <Button variant="secondary" onClick={close} disabled={form.submitting}>
            Cancel
          </Button>
          <Button type="submit" form={FORM_ID} loading={form.submitting}>
            Reschedule appointment
          </Button>
        </>
      }
    >
      <form id={FORM_ID} className="operations-form" onSubmit={form.submit} noValidate>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <p className="operations-text">
          <strong>{appointment.patientName}</strong> with {appointment.doctorName}
          <small>
            Now on {formatDate(appointment.date)} at {formatTime(appointment.startTime)}
          </small>
        </p>
        <Input
          label="New date"
          type="date"
          icon={Calendar}
          min={todayIso()}
          {...date}
          onChange={(e) => {
            date.onChange(e)
            form.setValues((v) => ({ ...v, startTime: '' }))
          }}
        />
        <fieldset className="operations-times">
          <legend>New time</legend>
          {values.date >= todayIso() ? (
            <FreeTimes
              key={`${values.date}-${timesVersion}`}
              appointmentId={appointment.id}
              date={values.date}
              value={values.startTime}
              onChange={time.onChange}
            />
          ) : (
            <p className="operations-muted">Choose a date to see free times.</p>
          )}
          {time.error && (
            <p className="operations-error" role="alert">
              {time.error}
            </p>
          )}
        </fieldset>
      </form>
    </Modal>
  )
}
