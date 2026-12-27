import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CalendarX } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, Card, Input, Loader, PageHeader, Table, useToast } from '../../components'
import { formatDate, formatTime, todayIso } from '../../lib/format.js'
import LoadError from './LoadError.jsx'
import RescheduleModal from './RescheduleModal.jsx'
import './operations.css'

const isReversed = ({ from, to }) => Boolean(from && to && from > to)

export default function ReschedulePage() {
  const toast = useToast()
  // The leave page links here with the dates and doctor already chosen
  const [params] = useSearchParams()
  const [dates, setDates] = useState({ from: params.get('from') ?? todayIso(), to: params.get('to') ?? '' })
  const [period, setPeriod] = useState(dates) // the last valid dates, which are loaded
  const [doctor, setDoctor] = useState(params.get('doctor') ?? '')
  const [moving, setMoving] = useState(null)

  const query = new URLSearchParams(Object.entries(period).filter(([, date]) => date))
  const { data, error, loading, reload } = useApi(`/admin/appointments?${query}`)

  const dateField = (name) => ({
    type: 'date',
    value: dates[name],
    onChange: (e) => {
      const next = { ...dates, [name]: e.target.value }
      setDates(next)
      if (!isReversed(next)) setPeriod(next)
    },
  })

  // Keep the chosen doctor listed even when their last visit was moved
  const doctorNames = [...new Set([...(data ?? []).map((a) => a.doctorName), doctor])].filter(Boolean).sort()

  const columns = [
    { key: 'date', header: 'Date', render: (a) => <span className="nowrap">{formatDate(a.date)}</span> },
    { key: 'startTime', header: 'Time', render: (a) => <span className="nowrap">{formatTime(a.startTime)}</span> },
    { key: 'patientName', header: 'Patient', render: (a) => <strong className="operations-text">{a.patientName}</strong> },
    {
      key: 'doctorName',
      header: 'Doctor',
      render: (a) => (
        <div className="operations-text">
          {a.doctorName}
          <small>{a.department}</small>
        </div>
      ),
    },
    {
      key: 'visit',
      header: 'Visit',
      render: (a) => (
        <div className="operations-text">
          {a.treatmentName ?? 'Consultation'}
          {a.reason && <small>{a.reason}</small>}
        </div>
      ),
    },
    {
      key: 'action',
      header: 'Action',
      render: (a) => (
        <Button size="sm" variant="secondary" aria-label={`Reschedule ${a.patientName}`} onClick={() => setMoving(a)}>
          Reschedule
        </Button>
      ),
    },
  ]

  let content
  if (loading) {
    content = <Loader label="Loading appointments" />
  } else if (error) {
    content = <LoadError title="Could not load appointments" error={error} onRetry={reload} />
  } else {
    content = (
      <Table
        columns={columns}
        rows={data.filter((a) => !doctor || a.doctorName === doctor)}
        emptyIcon={CalendarX}
        emptyTitle="No booked appointments"
        emptyMessage="There is nothing to move for these dates and this doctor."
      />
    )
  }

  return (
    <>
      <PageHeader title="Reschedule" subtitle="Move a booked appointment to another free time with the same doctor." />
      <Card>
        <div className="operations-filters">
          <Input label="From" {...dateField('from')} error={isReversed(dates) ? 'Choose a date before the end date' : undefined} />
          <Input label="To" {...dateField('to')} />
          <Input label="Doctor" as="select" value={doctor} onChange={(e) => setDoctor(e.target.value)}>
            <option value="">All doctors</option>
            {doctorNames.map((name) => (
              <option key={name}>{name}</option>
            ))}
          </Input>
        </div>
        {content}
      </Card>

      {moving && (
        <RescheduleModal
          appointment={moving}
          onClose={(changed) => {
            setMoving(null)
            if (changed) reload()
          }}
          onSaved={(a) => {
            setMoving(null)
            toast.success(`${a.patientName} was moved to ${formatDate(a.date)} at ${formatTime(a.startTime)}`)
            reload()
          }}
        />
      )}
    </>
  )
}
