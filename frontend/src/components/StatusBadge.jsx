import { CalendarCheck, CircleCheck, CircleX, Clock } from 'lucide-react'

const STATUSES = {
  BOOKED: ['info', CalendarCheck, 'Booked'],
  COMPLETED: ['success', CircleCheck, 'Completed'],
  CANCELLED: ['danger', CircleX, 'Cancelled'],
  PENDING: ['warning', Clock, 'Pending'],
  APPROVED: ['success', CircleCheck, 'Approved'],
  REJECTED: ['danger', CircleX, 'Rejected'],
  PAID: ['success', CircleCheck, 'Paid'],
}

/** status: any appointment, leave or payment status from the API */
export default function StatusBadge({ status }) {
  const [tone, Icon, label] = STATUSES[status] ?? ['info', Clock, status]
  return (
    <span className={`badge badge-${tone}`}>
      <Icon size={13} aria-hidden="true" />
      {label}
    </span>
  )
}
