import { useState } from 'react'
import { CircleAlert } from 'lucide-react'
import { api } from '../../api/client.js'
import { Button, Input, Modal, useToast } from '../../components'
import { formatDate, formatTime } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'

const FORM_ID = 'consultation-prescription-form'

// The same rules are enforced by the backend (ConsultationDtos)
function validate({ diagnosis, medicines }) {
  const errors = {}
  if (!diagnosis.trim()) errors.diagnosis = 'Enter a diagnosis'
  if (!medicines.trim()) errors.medicines = 'Enter at least one medicine'
  return errors
}

export default function PrescriptionModal({ appointment, onClose }) {
  const toast = useToast()
  const [discarding, setDiscarding] = useState(false)
  const form = useForm({ diagnosis: '', medicines: '', notes: '' }, validate, async (values) => {
    await api.post(`/doctor/appointments/${appointment.id}/prescription`, values)
    toast.success(`Prescription saved. ${appointment.patientName}'s visit is completed.`)
    onClose()
  })

  // A click outside the dialog also closes it, so do not lose typed text without asking
  const close = () => {
    if (form.submitting) return
    if (Object.values(form.values).some((text) => text.trim())) setDiscarding(true)
    else onClose()
  }

  return (
    <>
      <Modal
        open
        title="Write prescription"
        onClose={close}
        footer={
          <>
            <Button variant="secondary" onClick={close} disabled={form.submitting}>
              Cancel
            </Button>
            <Button type="submit" form={FORM_ID} loading={form.submitting}>
              Save prescription
            </Button>
          </>
        }
      >
        <form id={FORM_ID} className="consultation-form" onSubmit={form.submit} noValidate>
          <div>
            <h3 className="consultation-text">{appointment.patientName}</h3>
            <p className="consultation-muted">
              {formatDate(appointment.date)}, {formatTime(appointment.startTime)}
              {appointment.reason && ` · ${appointment.reason}`}
            </p>
          </div>
          {form.formError && (
            <p className="form-error" role="alert">
              <CircleAlert size={18} aria-hidden="true" />
              {form.formError}
            </p>
          )}
          <Input label="Diagnosis" maxLength={255} {...form.field('diagnosis')} />
          <Input
            label="Medicines"
            as="textarea"
            maxLength={2000}
            placeholder="Paracetamol 650 mg - twice daily after food - 5 days"
            hint="One per line: name, dose, how often, how long"
            {...form.field('medicines')}
          />
          <Input label="Notes (optional)" as="textarea" maxLength={2000} {...form.field('notes')} />
          <p className="consultation-muted">Saving completes the visit. The prescription cannot be changed afterwards.</p>
        </form>
      </Modal>
      {discarding && (
        <Modal
          open
          title="Discard prescription?"
          onClose={() => setDiscarding(false)}
          footer={
            <>
              <Button variant="secondary" onClick={() => setDiscarding(false)}>
                Keep writing
              </Button>
              <Button variant="danger" onClick={onClose}>
                Discard prescription
              </Button>
            </>
          }
        >
          <p>What you have written will be lost.</p>
        </Modal>
      )}
    </>
  )
}
