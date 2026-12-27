import { CalendarX } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { EmptyState, Loader } from '../../components'
import { formatTime } from '../../lib/format.js'
import LoadError from './LoadError.jsx'

/** Free start times with the appointment's doctor. Give it a new key to load again. */
export default function FreeTimes({ appointmentId, date, value, onChange }) {
  const { data, error, loading, reload } = useApi(`/admin/appointments/${appointmentId}/slots?date=${date}`)

  if (loading) return <Loader label="Finding free times" />
  if (error) return <LoadError title="Could not load free times" error={error} onRetry={reload} />
  if (data.length === 0) {
    return (
      <EmptyState
        icon={CalendarX}
        title="No free times on this day"
        message="The doctor is away or fully booked. Please try another date."
      />
    )
  }
  return (
    <div className="operations-slots">
      {data.map((time) => (
        <label key={time} className="operations-slot">
          <input type="radio" name="startTime" value={time} checked={value === time} onChange={onChange} />
          <span>{formatTime(time)}</span>
        </label>
      ))}
    </div>
  )
}
