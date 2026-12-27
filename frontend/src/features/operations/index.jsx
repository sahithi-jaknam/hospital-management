import { CalendarSync, ClipboardCheck } from 'lucide-react'
import LeaveApprovalsPage from './LeaveApprovalsPage.jsx'
import ReschedulePage from './ReschedulePage.jsx'

/** Pages this feature adds under /admin. Add an entry to add a page and its sidebar link. */
export default [
  { path: 'leave', label: 'Leave requests', icon: ClipboardCheck, element: <LeaveApprovalsPage /> },
  { path: 'reschedule', label: 'Reschedule', icon: CalendarSync, element: <ReschedulePage /> },
]
