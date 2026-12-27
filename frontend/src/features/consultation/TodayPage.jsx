import { CalendarDays } from 'lucide-react'
import AppointmentList from './AppointmentList.jsx'

export default function TodayPage() {
  return (
    <AppointmentList
      title="Today's appointments"
      subtitle="See today's patients and write prescriptions."
      path="/doctor/appointments/today"
      emptyIcon={CalendarDays}
      emptyTitle="No appointments today"
      emptyMessage="Patients who book you for today will show up here."
    />
  )
}
