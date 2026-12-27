import { FileText, ServerOff } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, EmptyState, Loader, Modal } from '../../components'
import { formatDate, formatTime } from '../../lib/format.js'

function Visit({ visit }) {
  const details = [
    ['Reason', visit.reason],
    ['Diagnosis', visit.diagnosis],
    ['Medicines', visit.medicines],
    ['Notes', visit.notes],
  ].filter(([, text]) => text)

  return (
    <li className="consultation-visit">
      <h3>
        {formatDate(visit.date)}, {formatTime(visit.startTime)}
      </h3>
      <p className="consultation-muted">
        {visit.doctorName} · {visit.department} · {visit.treatment || 'Consultation'}
      </p>
      <dl className="consultation-details">
        {details.map(([label, text]) => (
          <div key={label}>
            <dt>{label}</dt>
            <dd>{text}</dd>
          </div>
        ))}
      </dl>
      {!visit.diagnosis && <p className="consultation-muted">No prescription for this visit.</p>}
    </li>
  )
}

export default function HistoryModal({ patientId, patientName, onClose }) {
  const { data, error, loading, reload } = useApi(`/doctor/patients/${patientId}/history`)

  let content
  if (loading) {
    content = <Loader label="Loading history" />
  } else if (error) {
    content = (
      <EmptyState
        icon={ServerOff}
        title="Could not load the history"
        message={error.message}
        action={<Button onClick={reload}>Try again</Button>}
      />
    )
  } else {
    content = (
      <>
        <p className="consultation-muted">
          {data.dateOfBirth && `Born ${formatDate(data.dateOfBirth)} · `}
          {data.visits.length} completed {data.visits.length === 1 ? 'visit' : 'visits'}
        </p>
        {data.visits.length === 0 ? (
          <EmptyState icon={FileText} title="No completed visits yet" message="Visits and prescriptions will show up here." />
        ) : (
          <ul className="consultation-visits">
            {data.visits.map((visit) => (
              <Visit key={visit.id} visit={visit} />
            ))}
          </ul>
        )}
      </>
    )
  }

  return (
    <Modal
      open
      title={`History of ${patientName}`}
      onClose={onClose}
      footer={
        <Button variant="secondary" onClick={onClose}>
          Close history
        </Button>
      }
    >
      {content}
    </Modal>
  )
}
