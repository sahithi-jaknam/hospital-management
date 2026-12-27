import { Clock, Plane } from 'lucide-react'
import WorkingHoursPage from './WorkingHoursPage.jsx'
import LeavePage from './LeavePage.jsx'

/** Pages this feature adds under /doctor. Add an entry to add a page and its sidebar link. */
export default [
  { path: 'hours', label: 'Working hours', icon: Clock, element: <WorkingHoursPage /> },
  { path: 'leave', label: 'Leave', icon: Plane, element: <LeavePage /> },
]
