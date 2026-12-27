import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { CalendarClock, CalendarDays, CalendarX, CircleCheck, CreditCard, FileText, Plane, ServerOff, Stethoscope, Users } from 'lucide-react'
import { useApi } from '../api/useApi.js'
import { Button, Card, EmptyState, Loader, PageHeader, StatCard, StatusBadge, Table } from '../components'
import { useAuth } from '../context/AuthContext.jsx'
import { barProps, chartColors, gridProps, tooltipProps, xAxisProps, yAxisProps } from '../lib/chartTheme.js'
import { formatDate, formatMonth, formatTime } from '../lib/format.js'

const patientColumn = { key: 'patientName', header: 'Patient' }
const doctorColumn = { key: 'doctorName', header: 'Doctor' }

/** Stat keys come from OverviewController on the backend. */
const VIEWS = {
  PATIENT: {
    subtitle: 'Your appointments and care at a glance.',
    stats: [
      ['upcoming', 'Upcoming visits', CalendarClock, 'teal'],
      ['completed', 'Completed visits', CircleCheck, 'navy'],
      ['prescriptions', 'Prescriptions', FileText, 'violet'],
      ['pendingPayments', 'Payments due', CreditCard, 'amber'],
    ],
    columns: [doctorColumn, { key: 'department', header: 'Department' }],
  },
  DOCTOR: {
    subtitle: 'Your schedule and patients at a glance.',
    stats: [
      ['today', 'Appointments today', CalendarDays, 'teal'],
      ['upcoming', 'Upcoming', CalendarClock, 'navy'],
      ['completed', 'Completed visits', CircleCheck, 'violet'],
      ['patients', 'Your patients', Users, 'amber'],
    ],
    columns: [patientColumn],
  },
  ADMIN: {
    subtitle: 'What is happening across the hospital.',
    stats: [
      ['today', 'Appointments today', CalendarDays, 'teal'],
      ['doctors', 'Active doctors', Stethoscope, 'navy'],
      ['patients', 'Patients', Users, 'violet'],
      ['pendingLeave', 'Leave to review', Plane, 'amber'],
    ],
    columns: [patientColumn, doctorColumn, { key: 'department', header: 'Department' }],
  },
}

const whenColumns = [
  { key: 'date', header: 'Date', render: (a) => <span className="nowrap">{formatDate(a.date)}</span> },
  { key: 'startTime', header: 'Time', render: (a) => <span className="nowrap">{formatTime(a.startTime)}</span> },
  { key: 'status', header: 'Status', render: (a) => <StatusBadge status={a.status} /> },
]

export default function OverviewPage() {
  const { user } = useAuth()
  const { data, error, loading, reload } = useApi('/overview')
  const view = VIEWS[user.role]

  if (loading) return <Loader />
  if (error) {
    return (
      <Card>
        <EmptyState
          icon={ServerOff}
          title="Could not load your overview"
          message={error.message}
          action={<Button onClick={reload}>Try again</Button>}
        />
      </Card>
    )
  }

  const visits = data.visitsByMonth.map((v) => ({ month: formatMonth(v.month), Visits: v.count }))
  const hasVisits = visits.some((v) => v.Visits > 0)

  return (
    <>
      <PageHeader title={`Hello, ${user.fullName}`} subtitle={view.subtitle} />
      <div className="grid-stats">
        {view.stats.map(([key, label, icon, tone]) => (
          <StatCard key={key} label={label} value={data.stats[key]} icon={icon} tone={tone} />
        ))}
      </div>
      <div className="grid-overview">
        <Card title="Next appointments">
          <Table
            columns={[...view.columns, ...whenColumns]}
            rows={data.upcoming}
            emptyIcon={CalendarX}
            emptyTitle="No upcoming appointments"
            emptyMessage="New bookings will show up here."
          />
        </Card>
        <Card title="Completed visits" subtitle="Last six months">
          {hasVisits ? (
            <div role="img" aria-label={visits.map((v) => `${v.month}: ${v.Visits}`).join(', ')}>
              <ResponsiveContainer width="100%" height={260}>
                <BarChart data={visits} margin={{ top: 8, right: 8, bottom: 0, left: 0 }}>
                  <CartesianGrid {...gridProps} />
                  <XAxis dataKey="month" {...xAxisProps} />
                  <YAxis {...yAxisProps} />
                  <Tooltip {...tooltipProps} />
                  <Bar dataKey="Visits" fill={chartColors[0]} {...barProps} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <EmptyState icon={CircleCheck} title="No visits yet" message="Completed visits will be charted here." />
          )}
        </Card>
      </div>
    </>
  )
}
