import { CalendarPlus } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Button, Card } from '../../components'
import { formatMoney } from '../../lib/format.js'
import CatalogPage from './CatalogPage.jsx'

export default function TreatmentsPage() {
  const navigate = useNavigate()

  return (
    <CatalogPage
      title="Treatments"
      subtitle="Browse treatments and prices by department."
      path="/patient/treatments"
      searchLabel="Name or description"
      noun="treatment"
      renderItem={(treatment) => (
        <Card key={treatment.id} hover className="booking-item">
          <p className="booking-tag">{treatment.department}</p>
          <h2>{treatment.name}</h2>
          <p className="booking-text">{treatment.description}</p>
          <div className="booking-item-footer">
            <strong>{formatMoney(treatment.price)}</strong>
            <Button
              size="sm"
              icon={CalendarPlus}
              aria-label={`Book ${treatment.name}`}
              onClick={() => navigate(`/patient/book?treatment=${treatment.id}`)}
            >
              Book treatment
            </Button>
          </div>
        </Card>
      )}
    />
  )
}
