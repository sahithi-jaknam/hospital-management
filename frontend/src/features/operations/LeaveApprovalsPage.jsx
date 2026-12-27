import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { CalendarSync, ClipboardCheck } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, Card, Input, Loader, Modal, PageHeader, StatusBadge, Table, useToast } from '../../components'
import { formatDate } from '../../lib/format.js'
import DecideLeaveModal from './DecideLeaveModal.jsx'
import LoadError from './LoadError.jsx'
import './operations.css'

const countDays = ({ startDate, endDate }) => Math.round((Date.parse(endDate) - Date.parse(startDate)) / 86_400_000) + 1

export default function LeaveApprovalsPage() {
  const navigate = useNavigate()
  const toast = useToast()
  const [status, setStatus] = useState('PENDING')
  const { data, error, loading, reload } = useApi(`/admin/leave-requests${status && `?status=${status}`}`)
  const [deciding, setDeciding] = useState(null) // { leave, decision }
  const [affected, setAffected] = useState(null) // an approved leave with booked appointments

  // Opens the other page showing only the visits this leave affects
  const goReschedule = (leave) =>
    navigate(
      `/admin/reschedule?${new URLSearchParams({ from: leave.startDate, to: leave.endDate, doctor: leave.doctorName })}`,
    )

  const onDecided = (leave) => {
    setDeciding(null)
    toast.success(`Leave for ${leave.doctorName} was ${leave.status.toLowerCase()}`)
    if (leave.status === 'APPROVED' && leave.bookedAppointments > 0) setAffected(leave)
    reload()
  }

  const columns = [
    {
      key: 'doctorName',
      header: 'Doctor',
      render: (l) => (
        <div className="operations-text">
          <strong>{l.doctorName}</strong>
          <small>{l.department}</small>
        </div>
      ),
    },
    {
      key: 'dates',
      header: 'Dates',
      render: (l) => (
        <div className="operations-text">
          <span className="nowrap">{formatDate(l.startDate)}</span>
          {l.endDate !== l.startDate && (
            <>
              {' '}
              <span className="nowrap">to {formatDate(l.endDate)}</span>
            </>
          )}
          <small>{countDays(l) === 1 ? '1 day' : `${countDays(l)} days`}</small>
        </div>
      ),
    },
    {
      key: 'reason',
      header: 'Reason',
      render: (l) => (
        <div className="operations-text">
          {l.reason}
          {l.adminNote && <small>Note: {l.adminNote}</small>}
        </div>
      ),
    },
    { key: 'bookedAppointments', header: 'Booked visits' },
    { key: 'status', header: 'Status', render: (l) => <StatusBadge status={l.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (l) => {
        if (l.status === 'PENDING') {
          return (
            <div className="operations-actions">
              <Button size="sm" aria-label={`Approve leave for ${l.doctorName}`} onClick={() => setDeciding({ leave: l, decision: 'approve' })}>
                Approve
              </Button>
              <Button
                size="sm"
                variant="secondary"
                aria-label={`Reject leave for ${l.doctorName}`}
                onClick={() => setDeciding({ leave: l, decision: 'reject' })}
              >
                Reject
              </Button>
            </div>
          )
        }
        if (l.status === 'APPROVED' && l.bookedAppointments > 0) {
          return (
            <Button size="sm" variant="secondary" onClick={() => goReschedule(l)}>
              Reschedule visits
            </Button>
          )
        }
        return '–'
      },
    },
  ]

  let content
  if (loading) {
    content = <Loader label="Loading leave requests" />
  } else if (error) {
    content = <LoadError title="Could not load leave requests" error={error} onRetry={reload} />
  } else {
    content = (
      <Table
        columns={columns}
        rows={data}
        emptyIcon={ClipboardCheck}
        emptyTitle={status ? `No ${status.toLowerCase()} requests` : 'No leave requests yet'}
        emptyMessage={status === 'PENDING' ? 'You are all caught up.' : 'Requests from doctors will show up here.'}
      />
    )
  }

  return (
    <>
      <PageHeader title="Leave requests" subtitle="At most 2 leave days can be approved per doctor in a calendar month." />
      <Card
        title="Requests"
        action={
          <Input
            as="select"
            className="operations-status"
            aria-label="Filter by status"
            value={status}
            onChange={(e) => setStatus(e.target.value)}
          >
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
            <option value="">All statuses</option>
          </Input>
        }
      >
        {content}
      </Card>

      {deciding && (
        <DecideLeaveModal
          {...deciding}
          onClose={(changed) => {
            setDeciding(null)
            if (changed) reload()
          }}
          onDecided={onDecided}
        />
      )}

      <Modal
        open={affected !== null}
        title="Appointments to reschedule"
        onClose={() => setAffected(null)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setAffected(null)}>
              Later
            </Button>
            <Button icon={CalendarSync} onClick={() => goReschedule(affected)}>
              Reschedule visits
            </Button>
          </>
        }
      >
        {affected && (
          <p>
            The leave is approved, but {affected.doctorName} still has booked appointments on these days:{' '}
            {affected.bookedAppointments}. Please move them to another time.
          </p>
        )}
      </Modal>
    </>
  )
}
