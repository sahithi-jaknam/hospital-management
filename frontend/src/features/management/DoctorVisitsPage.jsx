import { useState } from 'react'
import { ChartColumn } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Card, EmptyState, Input, Loader, PageHeader, Table } from '../../components'
import { todayIso } from '../../lib/format.js'
import ActiveBadge from './ActiveBadge.jsx'
import AmountChart from './AmountChart.jsx'
import LoadError from './LoadError.jsx'
import './management.css'

const columns = [
  { key: 'fullName', header: 'Doctor', render: (d) => <strong className="management-text">{d.fullName}</strong> },
  { key: 'department', header: 'Department', render: (d) => <span className="management-text">{d.department}</span> },
  { key: 'active', header: 'Status', render: (d) => <ActiveBadge active={d.active} /> },
  { key: 'completedVisits', header: 'Completed visits' },
]

function lastSixMonths() {
  const start = new Date()
  start.setDate(1) // avoids 31 August minus six months becoming March
  start.setMonth(start.getMonth() - 5)
  return { from: start.toLocaleDateString('en-CA'), to: todayIso() }
}

const isReversed = ({ from, to }) => Boolean(from && to && from > to)

export default function DoctorVisitsPage() {
  const [dates, setDates] = useState(lastSixMonths) // what the inputs show
  const [period, setPeriod] = useState(dates) // the last valid dates, which are loaded
  const [department, setDepartment] = useState('')

  // An empty date means no limit on that side
  const query = new URLSearchParams(Object.entries(period).filter(([, date]) => date))
  const { data, error, loading, reload } = useApi(`/admin/dashboards/doctor-visits?${query}`)

  const dateField = (name) => ({
    type: 'date',
    max: todayIso(),
    value: dates[name],
    onChange: (e) => {
      const next = { ...dates, [name]: e.target.value }
      setDates(next)
      if (!isReversed(next)) setPeriod(next)
    },
  })

  const departments = [...new Set((data ?? []).map((d) => d.department))].sort()
  const rows = (data ?? []).filter((d) => !department || d.department === department)
  const total = rows.reduce((sum, d) => sum + d.completedVisits, 0)

  let content = <Loader label="Loading visits" />
  if (error) {
    content = <LoadError title="Could not load visits" error={error} onRetry={reload} />
  } else if (!loading && total === 0) {
    content = (
      <Card>
        <EmptyState icon={ChartColumn} title="No completed visits" message="Try other dates or another department." />
      </Card>
    )
  } else if (!loading) {
    content = (
      <>
        <Card title="Completed visits by doctor" subtitle={`${total} in total, busiest first`}>
          <AmountChart rows={rows} nameKey="fullName" valueKey="completedVisits" label="Completed visits" />
        </Card>
        <Card title="Details">
          <Table columns={columns} rows={rows} />
        </Card>
      </>
    )
  }

  return (
    <>
      <PageHeader title="Doctor visits" subtitle="See how many visits each doctor handles." />
      <div className="management-filters">
        <Input label="From" {...dateField('from')} error={isReversed(dates) ? 'Choose a date before the end date' : undefined} />
        <Input label="To" {...dateField('to')} />
        <Input label="Department" as="select" value={department} onChange={(e) => setDepartment(e.target.value)}>
          <option value="">All departments</option>
          {/* Keep the chosen one listed even while another period loads */}
          {[...new Set([...departments, department].filter(Boolean))].map((d) => (
            <option key={d}>{d}</option>
          ))}
        </Input>
      </div>
      <div className="management-stack">{content}</div>
    </>
  )
}
