import { useState } from 'react'
import { CircleCheck, CreditCard, ServerOff, Wallet } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, PageHeader, StatCard, StatusBadge, Table } from '../../components'
import { formatDate, formatMoney } from '../../lib/format.js'
import PayModal from './PayModal.jsx'
import { METHOD_LABELS } from './paymentMethods.js'
import './records.css'

const isCancelled = (p) => p.status === 'PENDING' && p.appointmentStatus === 'CANCELLED'
const isDue = (p) => p.status === 'PENDING' && !isCancelled(p)
const isPaid = (p) => p.status === 'PAID'
const total = (payments) => payments.reduce((sum, p) => sum + p.amount, 0)

const FILTERS = { ALL: () => true, DUE: isDue, PAID: isPaid }

export default function PaymentsPage() {
  const { data, error, loading, reload } = useApi('/patient/payments')
  const [filter, setFilter] = useState('ALL')
  const [paying, setPaying] = useState(null)

  const columns = [
    { key: 'visitDate', header: 'Visit date', render: (p) => <span className="nowrap">{formatDate(p.visitDate)}</span> },
    { key: 'doctorName', header: 'Doctor' },
    { key: 'treatmentName', header: 'For', render: (p) => p.treatmentName ?? 'Consultation' },
    { key: 'amount', header: 'Amount', render: (p) => <strong>{formatMoney(p.amount)}</strong> },
    { key: 'status', header: 'Status', render: (p) => <StatusBadge status={isCancelled(p) ? 'CANCELLED' : p.status} /> },
    {
      key: 'payment',
      header: 'Payment',
      render: (p) => {
        if (isDue(p)) {
          return (
            <Button
              size="sm"
              icon={CreditCard}
              aria-label={`Pay ${formatMoney(p.amount)} for ${p.doctorName}`}
              onClick={() => setPaying(p)}
            >
              Pay now
            </Button>
          )
        }
        if (isCancelled(p)) return <span className="records-muted">Nothing to pay</span>
        return (
          <div>
            {METHOD_LABELS[p.method]}, {formatDate(p.paidAt)}
            <p className="records-muted">{p.transactionRef}</p>
          </div>
        )
      },
    },
  ]

  const renderBody = () => {
    // Keep the table on screen while it refreshes after a payment
    if (loading && !data) return <Loader label="Loading payments" />
    if (error) {
      return (
        <Card>
          <EmptyState
            icon={ServerOff}
            title="Could not load your payments"
            message={error.message}
            action={<Button onClick={reload}>Try again</Button>}
          />
        </Card>
      )
    }
    const due = data.filter(isDue)
    const paid = data.filter(isPaid)
    return (
      <>
        <div className="grid-stats">
          <StatCard label="To pay" value={formatMoney(total(due))} icon={Wallet} tone="amber" hint={`${due.length} due`} />
          <StatCard label="Paid so far" value={formatMoney(total(paid))} icon={CircleCheck} hint={`${paid.length} paid`} />
        </div>
        <Card
          title="Your payments"
          action={
            data.length > 0 && (
              <Input as="select" aria-label="Show payments" value={filter} onChange={(e) => setFilter(e.target.value)}>
                <option value="ALL">All payments</option>
                <option value="DUE">To pay</option>
                <option value="PAID">Paid</option>
              </Input>
            )
          }
        >
          <Table
            columns={columns}
            rows={data.filter(FILTERS[filter])}
            emptyIcon={CreditCard}
            emptyTitle={{ ALL: 'No payments yet', DUE: 'Nothing to pay', PAID: 'No paid visits yet' }[filter]}
            emptyMessage={
              { ALL: 'Payments appear here when you book a visit.', DUE: 'You are all caught up.', PAID: 'Payments you make will be listed here.' }[filter]
            }
          />
        </Card>
      </>
    )
  }

  return (
    <>
      <PageHeader title="Payments" subtitle="See what is due and pay for your visits." />
      {renderBody()}
      {paying && <PayModal payment={paying} onClose={() => setPaying(null)} onChanged={reload} />}
    </>
  )
}
