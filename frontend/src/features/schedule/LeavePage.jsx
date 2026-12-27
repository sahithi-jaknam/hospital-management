import { useState } from 'react'
import { CircleAlert, Plane, Plus, ServerOff } from 'lucide-react'
import { api } from '../../api/client.js'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, Modal, PageHeader, StatusBadge, Table, useToast } from '../../components'
import { formatDate, todayIso } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'
import './schedule.css'

const MAX_REASON = 255
const FORM_ID = 'schedule-leave-form'

const countDays = ({ startDate, endDate }) => Math.round((Date.parse(endDate) - Date.parse(startDate)) / 86_400_000) + 1

const dateRange = ({ startDate, endDate }) =>
  startDate === endDate ? formatDate(startDate) : `${formatDate(startDate)} to ${formatDate(endDate)}`

// The same rules are enforced by the backend (ScheduleDtos and ScheduleService)
function validate({ startDate, endDate, reason }) {
  const errors = {}
  if (!startDate) errors.startDate = 'Choose the first day'
  else if (startDate < todayIso()) errors.startDate = 'Leave must start today or later'
  if (!endDate) errors.endDate = 'Choose the last day'
  else if (startDate && endDate < startDate) errors.endDate = 'Cannot be before the first day'
  if (!reason.trim()) errors.reason = 'Enter a reason'
  return errors
}

function RequestLeaveModal({ onClose, onSaved }) {
  const toast = useToast()
  const form = useForm({ startDate: '', endDate: '', reason: '' }, validate, async (values) => {
    await api.post('/doctor/leave-requests', { ...values, reason: values.reason.trim() })
    toast.success('Leave requested. An admin will review it.')
    onSaved()
  })
  const close = () => !form.submitting && onClose()

  return (
    <Modal
      open
      title="Request leave"
      onClose={close}
      footer={
        <>
          <Button variant="secondary" onClick={close} disabled={form.submitting}>
            Cancel
          </Button>
          <Button type="submit" form={FORM_ID} loading={form.submitting}>
            Request leave
          </Button>
        </>
      }
    >
      <form id={FORM_ID} className="schedule-form" onSubmit={form.submit} noValidate>
        {form.formError && (
          <p className="form-error" role="alert">
            <CircleAlert size={18} aria-hidden="true" />
            {form.formError}
          </p>
        )}
        <div className="form-row">
          <Input label="First day" type="date" min={todayIso()} {...form.field('startDate')} />
          <Input
            label="Last day"
            type="date"
            min={form.values.startDate || todayIso()}
            hint="Same as the first day for one day"
            {...form.field('endDate')}
          />
        </div>
        <Input
          label="Reason"
          as="textarea"
          maxLength={MAX_REASON}
          placeholder="For example, medical conference"
          {...form.field('reason')}
        />
      </form>
    </Modal>
  )
}

function WithdrawModal({ leave, onClose, onDone }) {
  const toast = useToast()
  const [withdrawing, setWithdrawing] = useState(false)
  const close = () => !withdrawing && onClose()

  const withdraw = async () => {
    setWithdrawing(true)
    try {
      await api.delete(`/doctor/leave-requests/${leave.id}`)
      toast.success('Leave request withdrawn')
    } catch (error) {
      toast.error(error.message)
    }
    // Also after an error: an admin may have just decided this request
    onDone()
  }

  return (
    <Modal
      open
      title="Withdraw leave request?"
      onClose={close}
      footer={
        <>
          <Button variant="secondary" onClick={close} disabled={withdrawing}>
            Keep request
          </Button>
          <Button variant="danger" onClick={withdraw} loading={withdrawing}>
            Withdraw request
          </Button>
        </>
      }
    >
      <p>Your request for {dateRange(leave)} will be removed. You can request these days again later.</p>
    </Modal>
  )
}

export default function LeavePage() {
  const { data, error, loading, reload } = useApi('/doctor/leave-requests')
  const [status, setStatus] = useState('')
  const [requesting, setRequesting] = useState(false)
  const [withdrawing, setWithdrawing] = useState(null)

  const columns = [
    {
      key: 'dates',
      header: 'Dates',
      render: (l) => (
        <span>
          <span className="nowrap">{formatDate(l.startDate)}</span>
          {l.endDate !== l.startDate && (
            <>
              {' '}
              <span className="nowrap">to {formatDate(l.endDate)}</span>
            </>
          )}
        </span>
      ),
    },
    { key: 'days', header: 'Days', render: countDays },
    { key: 'reason', header: 'Reason', render: (l) => <span className="schedule-text">{l.reason}</span> },
    { key: 'status', header: 'Status', render: (l) => <StatusBadge status={l.status} /> },
    { key: 'adminNote', header: 'Admin note', render: (l) => <span className="schedule-text">{l.adminNote || '–'}</span> },
    {
      key: 'action',
      header: 'Action',
      render: (l) =>
        l.status === 'PENDING' ? (
          <Button variant="secondary" size="sm" onClick={() => setWithdrawing(l)}>
            Withdraw
          </Button>
        ) : (
          '–'
        ),
    },
  ]

  const requestButton = (
    <Button icon={Plus} onClick={() => setRequesting(true)}>
      Request leave
    </Button>
  )

  let content
  if (loading && !data) {
    content = <Loader label="Loading your leave requests" />
  } else if (error) {
    content = (
      <EmptyState
        icon={ServerOff}
        title="Could not load your leave requests"
        message={error.message}
        action={<Button onClick={reload}>Try again</Button>}
      />
    )
  } else if (data.length === 0) {
    content = (
      <EmptyState
        icon={Plane}
        title="No leave requests yet"
        message="Request leave and follow its status here."
        action={requestButton}
      />
    )
  } else {
    content = (
      <Table
        columns={columns}
        rows={data.filter((l) => !status || l.status === status)}
        emptyIcon={Plane}
        emptyTitle={`No ${status.toLowerCase()} requests`}
        emptyMessage="Choose another status to see your other requests."
      />
    )
  }

  return (
    <>
      <PageHeader
        title="Leave"
        subtitle="At most 2 leave days can be approved per calendar month."
        action={data?.length > 0 && requestButton}
      />
      <Card
        title="Your requests"
        subtitle="Patients can still book you until leave is approved."
        action={
          data?.length > 0 && (
            <Input as="select" className="schedule-filter" aria-label="Filter by status" value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="">All statuses</option>
              <option value="PENDING">Pending</option>
              <option value="APPROVED">Approved</option>
              <option value="REJECTED">Rejected</option>
            </Input>
          )
        }
      >
        {content}
      </Card>
      {requesting && (
        <RequestLeaveModal
          onClose={() => setRequesting(false)}
          onSaved={() => {
            setRequesting(false)
            setStatus('')
            reload()
          }}
        />
      )}
      {withdrawing && (
        <WithdrawModal
          leave={withdrawing}
          onClose={() => setWithdrawing(null)}
          onDone={() => {
            setWithdrawing(null)
            reload()
          }}
        />
      )}
    </>
  )
}
