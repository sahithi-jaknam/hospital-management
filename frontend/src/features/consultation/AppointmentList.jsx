import { useState } from 'react'
import { ListFilter, Search, SearchX, ServerOff } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, PageHeader, StatusBadge, Table } from '../../components'
import { formatDate, formatTime } from '../../lib/format.js'
import HistoryModal from './HistoryModal.jsx'
import PrescriptionModal from './PrescriptionModal.jsx'
import './consultation.css'

const matches = (appointment, search) =>
  [appointment.patientName, appointment.reason, appointment.treatment].some((text) =>
    text?.toLowerCase().includes(search.trim().toLowerCase()),
  )

/** The filterable appointment table used by the today and past pages. */
export default function AppointmentList({ title, subtitle, path, showDate = false, emptyIcon, emptyTitle, emptyMessage }) {
  const { data, error, loading, reload } = useApi(path)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('')
  const [prescribing, setPrescribing] = useState(null)
  const [historyOf, setHistoryOf] = useState(null)

  const columns = [
    ...(showDate
      ? [{ key: 'date', header: 'Date', render: (a) => <span className="nowrap">{formatDate(a.date)}</span> }]
      : []),
    { key: 'startTime', header: 'Time', render: (a) => <span className="nowrap">{formatTime(a.startTime)}</span> },
    { key: 'patientName', header: 'Patient', render: (a) => <span className="consultation-text">{a.patientName}</span> },
    { key: 'treatment', header: 'Visit type', render: (a) => a.treatment || 'Consultation' },
    { key: 'reason', header: 'Reason', render: (a) => <span className="consultation-text">{a.reason || '–'}</span> },
    { key: 'status', header: 'Status', render: (a) => <StatusBadge status={a.status} /> },
    {
      key: 'actions',
      header: 'Actions',
      // A cancelled appointment gives the doctor no access to the patient's history
      render: (a) =>
        a.status === 'CANCELLED' ? (
          '–'
        ) : (
          <div className="consultation-actions">
            {a.status === 'BOOKED' && (
              <Button size="sm" onClick={() => setPrescribing(a)}>
                Write prescription
              </Button>
            )}
            <Button variant="secondary" size="sm" onClick={() => setHistoryOf(a)}>
              View history
            </Button>
          </div>
        ),
    },
  ]

  const clear = () => {
    setSearch('')
    setStatus('')
  }

  const renderRows = () => {
    const rows = data.filter((a) => (!status || a.status === status) && matches(a, search))
    if (rows.length === 0) {
      return (
        <EmptyState
          icon={SearchX}
          title="No appointments found"
          message="Try another word or status."
          action={
            <Button variant="secondary" onClick={clear}>
              Clear filters
            </Button>
          }
        />
      )
    }
    return (
      <>
        <p className="consultation-count" role="status">
          {rows.length} {rows.length === 1 ? 'appointment' : 'appointments'}
        </p>
        <Table columns={columns} rows={rows} />
      </>
    )
  }

  let content
  if (loading && !data) {
    content = <Loader label="Loading appointments" />
  } else if (error) {
    content = (
      <EmptyState
        icon={ServerOff}
        title="Could not load appointments"
        message={error.message}
        action={<Button onClick={reload}>Try again</Button>}
      />
    )
  } else if (data.length === 0) {
    content = <EmptyState icon={emptyIcon} title={emptyTitle} message={emptyMessage} />
  } else {
    content = renderRows()
  }

  return (
    <>
      <PageHeader title={title} subtitle={subtitle} />
      {data?.length > 0 && (
        <div className="consultation-filters">
          <Input
            label="Search by patient, visit type or reason"
            type="search"
            icon={Search}
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <Input label="Status" as="select" icon={ListFilter} value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All statuses</option>
            <option value="BOOKED">Booked</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </Input>
        </div>
      )}
      <Card>{content}</Card>
      {prescribing && (
        <PrescriptionModal
          appointment={prescribing}
          onClose={() => {
            setPrescribing(null)
            // Also without saving: the appointment may have changed in the meantime
            reload()
          }}
        />
      )}
      {historyOf && <HistoryModal patientId={historyOf.patientId} patientName={historyOf.patientName} onClose={() => setHistoryOf(null)} />}
    </>
  )
}
