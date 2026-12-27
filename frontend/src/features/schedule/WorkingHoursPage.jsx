import { useState } from 'react'
import { CircleAlert, Clock, Save, ServerOff } from 'lucide-react'
import { api } from '../../api/client.js'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, PageHeader, useToast } from '../../components'
import { formatTime } from '../../lib/format.js'
import { useForm } from '../../lib/useForm.js'
import './schedule.css'

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY']
const dayName = (day) => day[0] + day.slice(1).toLowerCase()

/** Every half hour of the day, as HH:mm:ss */
const TIMES = Array.from(
  { length: 48 },
  (_, i) => `${String(Math.floor(i / 2)).padStart(2, '0')}:${i % 2 ? '30' : '00'}:00`,
)

/** Form values are flat: MONDAY, MONDAY.start and MONDAY.end. Days off keep default times ready to use. */
function toValues(week) {
  const values = {}
  for (const day of DAYS) {
    const hours = week.find((h) => h.dayOfWeek === day)
    values[day] = Boolean(hours)
    values[`${day}.start`] = hours?.startTime ?? '09:00:00'
    values[`${day}.end`] = hours?.endTime ?? '17:00:00'
  }
  return values
}

const toWeek = (values) =>
  DAYS.filter((day) => values[day]).map((day) => ({
    dayOfWeek: day,
    startTime: values[`${day}.start`],
    endTime: values[`${day}.end`],
  }))

// The same rule is enforced by the backend (ScheduleService)
function validate(values) {
  const errors = {}
  for (const { dayOfWeek, startTime, endTime } of toWeek(values)) {
    if (endTime <= startTime) errors[`${dayOfWeek}.end`] = 'Must be after the start time'
  }
  return errors
}

function WeekForm({ week }) {
  const toast = useToast()
  const [saved, setSaved] = useState(week)
  const form = useForm(toValues(week), validate, async (values) => {
    setSaved(await api.put('/doctor/working-hours', toWeek(values)))
    toast.success('Working hours saved')
  })
  const changed = JSON.stringify(toWeek(form.values)) !== JSON.stringify(toWeek(toValues(saved)))

  return (
    <form className="schedule-form" onSubmit={form.submit} noValidate>
      <ul className="schedule-days">
        {DAYS.map((day) => (
          <li key={day} className="schedule-day">
            <label className="schedule-toggle">
              <input
                type="checkbox"
                checked={form.values[day]}
                onChange={(e) => {
                  const { checked } = e.target
                  form.setValues((v) => ({ ...v, [day]: checked }))
                }}
              />
              {dayName(day)}
            </label>
            {form.values[day] ? (
              <div className="schedule-times">
                {['start', 'end'].map((edge) => (
                  <Input
                    key={edge}
                    as="select"
                    label={edge === 'start' ? 'From' : 'To'}
                    aria-label={`${dayName(day)} ${edge} time`}
                    {...form.field(`${day}.${edge}`)}
                  >
                    {TIMES.map((time) => (
                      <option key={time} value={time}>
                        {formatTime(time)}
                      </option>
                    ))}
                  </Input>
                ))}
              </div>
            ) : (
              <span className="schedule-off">Day off</span>
            )}
          </li>
        ))}
      </ul>
      {form.formError && (
        <p className="form-error" role="alert">
          <CircleAlert size={18} aria-hidden="true" />
          {form.formError}
        </p>
      )}
      <div className="schedule-actions">
        <Button
          variant="secondary"
          disabled={!changed || form.submitting}
          onClick={() => form.setValues(toValues(saved))}
        >
          Undo changes
        </Button>
        <Button type="submit" icon={Save} disabled={!changed} loading={form.submitting}>
          Save working hours
        </Button>
      </div>
    </form>
  )
}

export default function WorkingHoursPage() {
  const { data, error, loading, reload } = useApi('/doctor/working-hours')
  const [settingUp, setSettingUp] = useState(false)

  let content
  if (loading) {
    content = <Loader label="Loading your working hours" />
  } else if (error) {
    content = (
      <EmptyState
        icon={ServerOff}
        title="Could not load your working hours"
        message={error.message}
        action={<Button onClick={reload}>Try again</Button>}
      />
    )
  } else if (data.length === 0 && !settingUp) {
    content = (
      <EmptyState
        icon={Clock}
        title="No working hours yet"
        message="Patients cannot book you until you choose your working days."
        action={<Button onClick={() => setSettingUp(true)}>Set working hours</Button>}
      />
    )
  } else {
    content = <WeekForm week={data} />
  }

  return (
    <>
      <PageHeader title="Working hours" subtitle="Set the days and times you see patients." />
      <Card title="Your week" subtitle="Untick a day to take it off. Appointments already booked are not changed.">
        {content}
      </Card>
    </>
  )
}
