import { Building2, CircleCheck, IndianRupee, Stethoscope } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Card, EmptyState, Loader, PageHeader, StatCard, Table } from '../../components'
import { formatMoney } from '../../lib/format.js'
import AmountChart from './AmountChart.jsx'
import LoadError from './LoadError.jsx'
import './management.css'

const columns = [
  { key: 'department', header: 'Department', render: (d) => <strong className="management-text">{d.department}</strong> },
  { key: 'doctors', header: 'Active doctors' },
  { key: 'completedVisits', header: 'Completed visits' },
  { key: 'paidRevenue', header: 'Paid revenue', render: (d) => <span className="nowrap">{formatMoney(d.paidRevenue)}</span> },
]

const sum = (rows, key) => rows.reduce((total, row) => total + row[key], 0)

function Dashboard({ rows }) {
  if (rows.length === 0) {
    return (
      <Card>
        <EmptyState icon={Building2} title="No departments yet" message="Departments appear here once they have a doctor." />
      </Card>
    )
  }
  const visits = sum(rows, 'completedVisits')
  const revenue = sum(rows, 'paidRevenue')
  return (
    <div className="management-stack">
      <div className="grid-stats">
        <StatCard label="Departments" value={rows.length} icon={Building2} tone="teal" />
        <StatCard label="Active doctors" value={sum(rows, 'doctors')} icon={Stethoscope} tone="navy" />
        <StatCard label="Completed visits" value={visits} icon={CircleCheck} tone="violet" />
        <StatCard label="Paid revenue" value={formatMoney(revenue)} icon={IndianRupee} tone="amber" />
      </div>
      <div className="management-charts">
        <Card title="Completed visits" subtitle="By department, all time">
          {visits > 0 ? (
            <AmountChart rows={rows} nameKey="department" valueKey="completedVisits" label="Completed visits" />
          ) : (
            <EmptyState icon={CircleCheck} title="No visits yet" message="Completed visits will be charted here." />
          )}
        </Card>
        <Card title="Paid revenue" subtitle="By department, all time">
          {revenue > 0 ? (
            <AmountChart rows={rows} nameKey="department" valueKey="paidRevenue" label="Paid revenue" format={formatMoney} />
          ) : (
            <EmptyState icon={IndianRupee} title="No revenue yet" message="Paid visits will be charted here." />
          )}
        </Card>
      </div>
      <Card title="All departments">
        <Table columns={columns} rows={rows} />
      </Card>
    </div>
  )
}

export default function DepartmentsPage() {
  const { data, error, loading, reload } = useApi('/admin/dashboards/departments')
  return (
    <>
      <PageHeader title="Departments" subtitle="Compare visits and revenue between departments." />
      {loading && <Loader label="Loading departments" />}
      {error && <LoadError title="Could not load departments" error={error} onRetry={reload} />}
      {!loading && data && <Dashboard rows={data.map((d) => ({ ...d, id: d.department }))} />}
    </>
  )
}
