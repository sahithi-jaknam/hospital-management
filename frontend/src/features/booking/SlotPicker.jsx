import { CalendarX, ServerOff } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, EmptyState, Loader } from '../../components'
import { formatTime } from '../../lib/format.js'

/** Free start times for one doctor and day. Give it a new key to load again. */
export default function SlotPicker({ doctorId, date, value, onChange }) {
  const { data, error, loading, reload } = useApi(`/patient/doctors/${doctorId}/slots?date=${date}`)

  if (loading) return <Loader label="Finding free times" />
  if (error) {
    return (
      <EmptyState
        icon={ServerOff}
        title="Could not load free times"
        message={error.message}
        action={
          <Button variant="secondary" onClick={reload}>
            Try again
          </Button>
        }
      />
    )
  }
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
    <div className="booking-slots">
      {data.map((time) => (
        <label key={time} className="booking-slot">
          <input type="radio" name="startTime" value={time} checked={value === time} onChange={onChange} />
          <span>{formatTime(time)}</span>
        </label>
      ))}
    </div>
  )
}
