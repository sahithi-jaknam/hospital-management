import { CalendarPlus } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { Button, Card } from '../../components'
import { formatMoney } from '../../lib/format.js'
import CatalogPage from './CatalogPage.jsx'

export default function DoctorsPage() {
  const navigate = useNavigate()

  return (
    <CatalogPage
      title="Find a doctor"
      subtitle="Search our specialists and book a visit."
      path="/patient/doctors"
      searchLabel="Name or specialization"
      noun="doctor"
      renderItem={(doctor) => (
        <Card key={doctor.id} hover className="booking-item">
          <p className="booking-tag">{doctor.department}</p>
          <h2>{doctor.fullName}</h2>
          <p className="booking-muted">{doctor.specialization}</p>
          <p className="booking-text">{doctor.bio}</p>
          <p className="booking-muted">
            {[doctor.qualification, `${doctor.experienceYears} years of experience`].filter(Boolean).join(' · ')}
          </p>
          <div className="booking-item-footer">
            <span>
              <strong>{formatMoney(doctor.consultationFee)}</strong> per visit
            </span>
            <Button
              size="sm"
              icon={CalendarPlus}
              aria-label={`Book a visit with ${doctor.fullName}`}
              onClick={() => navigate(`/patient/book?doctor=${doctor.id}`)}
            >
              Book visit
            </Button>
          </div>
        </Card>
      )}
    />
  )
}
