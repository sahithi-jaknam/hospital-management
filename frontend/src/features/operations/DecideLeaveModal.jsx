import { CircleAlert } from 'lucide-react'
import { api } from '../../api/client.js'
import { Button, Input, Modal } from '../../components'
import { formatDate } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'

const FORM_ID = 'operations-decide-form'

/** decision: approve | reject. onClose(changed) is told whether the list may be out of date. */
export default function DecideLeaveModal({ leave, decision, onClose, onDecided }) {
  const approving = decision === 'approve'
  const form = useForm({ adminNote: '' }, () => ({}), async ({ adminNote }) => {
    onDecided(await api.post(`/admin/leave-requests/${leave.id}/${decision}`, { adminNote: adminNote.trim() }))
  })
  // After an error, another admin may have just decided this request
  const close = () => !form.submitting && onClose(Boolean(form.formError))

  return (
    <Modal
      open
      title={approving ? 'Approve leave?' : 'Reject leave?'}
      onClose={close}
      footer={
        <>
          <Button variant="secondary" onClick={close} disabled={form.submitting}>
            Cancel
          </Button>
          <Button type="submit" form={FORM_ID} variant={approving ? 'primary' : 'danger'} loading={form.submitting}>
            {approving ? 'Approve leave' : 'Reject leave'}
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
          <strong>{leave.doctorName}</strong>, {formatDate(leave.startDate)}
          {leave.endDate !== leave.startDate && ` to ${formatDate(leave.endDate)}`}
          <small>{leave.reason}</small>
        </p>
        {approving && leave.bookedAppointments > 0 && (
          <p className="operations-note">
            Appointments booked on these days: {leave.bookedAppointments}. They will need to be rescheduled.
          </p>
        )}
        <Input
          label="Note to the doctor (optional)"
          as="textarea"
          maxLength={255}
          {...form.field('adminNote')}
        />
      </form>
    </Modal>
  )
}
