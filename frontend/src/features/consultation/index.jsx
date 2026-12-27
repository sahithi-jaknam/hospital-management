import { CalendarDays, History } from 'lucide-react'
import TodayPage from './TodayPage.jsx'
import PastAppointmentsPage from './PastAppointmentsPage.jsx'

/** Pages this feature adds under /doctor. Add an entry to add a page and its sidebar link. */
export default [
  { path: 'today', label: 'Today', icon: CalendarDays, element: <TodayPage /> },
  { path: 'past', label: 'Past appointments', icon: History, element: <PastAppointmentsPage /> },
]
