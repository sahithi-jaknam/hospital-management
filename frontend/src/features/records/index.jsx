import { CreditCard, FileText } from 'lucide-react'
import PrescriptionsPage from './PrescriptionsPage.jsx'
import PaymentsPage from './PaymentsPage.jsx'

/** Pages this feature adds under /patient. Add an entry to add a page and its sidebar link. */
export default [
  { path: 'prescriptions', label: 'Prescriptions', icon: FileText, element: <PrescriptionsPage /> },
  { path: 'payments', label: 'Payments', icon: CreditCard, element: <PaymentsPage /> },
]
