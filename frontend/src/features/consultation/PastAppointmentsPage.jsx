import { History } from 'lucide-react'
import AppointmentList from './AppointmentList.jsx'

export default function PastAppointmentsPage() {
  return (
    <AppointmentList
      title="Past appointments"
      subtitle="Look back at earlier visits and patient history."
      path="/doctor/appointments/past"
      showDate
      emptyIcon={History}
      emptyTitle="No past appointments yet"
      emptyMessage="Appointments move here the day after they take place."
    />
  )
}
