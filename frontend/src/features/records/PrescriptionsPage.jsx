import { useState } from 'react'
import { FileText, Pill, Search, SearchX, ServerOff } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, PageHeader } from '../../components'
import { formatDate } from '../../lib/format.js'
import './records.css'

const matches = (prescription, search) =>
  [prescription.diagnosis, prescription.doctorName, prescription.department, prescription.medicines]
    .join(' ')
    .toLowerCase()
    .includes(search.trim().toLowerCase())

export default function PrescriptionsPage() {
  const { data, error, loading, reload } = useApi('/patient/prescriptions')
  const [search, setSearch] = useState('')

  const renderBody = () => {
    if (loading) return <Loader label="Loading prescriptions" />
    if (error) {
      return (
        <Card>
          <EmptyState
            icon={ServerOff}
            title="Could not load your prescriptions"
            message={error.message}
            action={<Button onClick={reload}>Try again</Button>}
          />
        </Card>
      )
    }
    if (data.length === 0) {
      return (
        <Card>
          <EmptyState
            icon={FileText}
            title="No prescriptions yet"
            message="After a visit, your doctor's prescription will appear here."
          />
        </Card>
      )
    }

    const found = data.filter((p) => matches(p, search))
    return (
      <>
        <div className="records-search">
          <Input
            label="Search"
            type="search"
            icon={Search}
            placeholder="Diagnosis, medicine or doctor"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
        {found.length === 0 ? (
          <Card>
            <EmptyState
              icon={SearchX}
              title="No prescriptions found"
              message="Try another word."
              action={
                <Button variant="secondary" onClick={() => setSearch('')}>
                  Clear search
                </Button>
              }
            />
          </Card>
        ) : (
          <div className="records-grid">
            {found.map((p) => (
              <Card key={p.id} title={p.diagnosis} subtitle={`${p.doctorName} · ${p.department}`}>
                <p className="records-muted">
                  {formatDate(p.visitDate)} · {p.treatmentName ?? 'Consultation'}
                </p>
                <h3 className="records-heading">Medicines</h3>
                <ul className="records-medicines">
                  {p.medicines
                    .split('\n')
                    .filter((line) => line.trim())
                    .map((line, i) => (
                      <li key={i}>
                        <Pill size={17} aria-hidden="true" />
                        {line}
                      </li>
                    ))}
                </ul>
                {p.notes && (
                  <>
                    <h3 className="records-heading">Doctor's notes</h3>
                    <p className="records-notes">{p.notes}</p>
                  </>
                )}
              </Card>
            ))}
          </div>
        )}
      </>
    )
  }

  return (
    <>
      <PageHeader title="Prescriptions" subtitle="What your doctors prescribed, newest first." />
      {renderBody()}
    </>
  )
}
