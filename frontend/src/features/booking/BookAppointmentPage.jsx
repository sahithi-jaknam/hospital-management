import { ServerOff } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Loader, PageHeader } from '../../components'
import BookingForm from './BookingForm.jsx'
import './booking.css'

/** Loads the choices, then shows the form. ?doctor= or ?treatment= preselects one. */
export default function BookAppointmentPage() {
  const [params] = useSearchParams()
  const doctors = useApi('/patient/doctors')
  const treatments = useApi('/patient/treatments')
  const error = doctors.error || treatments.error

  const reload = () => {
    doctors.reload()
    treatments.reload()
  }

  const renderBody = () => {
    if (error) {
      return (
        <Card>
          <EmptyState
            icon={ServerOff}
            title="Could not load the booking form"
            message={error.message}
            action={<Button onClick={reload}>Try again</Button>}
          />
        </Card>
      )
    }
    if (doctors.loading || treatments.loading) return <Loader />
    return (
      <BookingForm
        key={params.toString()}
        doctors={doctors.data}
        treatments={treatments.data}
        doctorId={params.get('doctor')}
        treatmentId={params.get('treatment')}
      />
    )
  }

  return (
    <>
      <PageHeader title="Book appointment" subtitle="Pick a doctor, a day and a free time. Visits last 30 minutes." />
      {renderBody()}
    </>
  )
}
