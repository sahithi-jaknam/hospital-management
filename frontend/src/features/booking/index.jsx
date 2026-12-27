import { CalendarPlus, HeartPulse, Stethoscope } from 'lucide-react'
import DoctorsPage from './DoctorsPage.jsx'
import TreatmentsPage from './TreatmentsPage.jsx'
import BookAppointmentPage from './BookAppointmentPage.jsx'

/** Pages this feature adds under /patient. Add an entry to add a page and its sidebar link. */
export default [
  { path: 'doctors', label: 'Find a doctor', icon: Stethoscope, element: <DoctorsPage /> },
  { path: 'treatments', label: 'Treatments', icon: HeartPulse, element: <TreatmentsPage /> },
  { path: 'book', label: 'Book appointment', icon: CalendarPlus, element: <BookAppointmentPage /> },
]
