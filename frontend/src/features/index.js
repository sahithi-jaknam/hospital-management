import booking from './booking'
import consultation from './consultation'
import management from './management'
import operations from './operations'
import records from './records'
import schedule from './schedule'

/**
 * Pages for each role, used for both the sidebar and the routes.
 * Each feature lists its own pages in its index.jsx, so this file never needs to change.
 */
export const pagesByRole = {
  PATIENT: [...booking, ...records],
  DOCTOR: [...consultation, ...schedule],
  ADMIN: [...management, ...operations],
}
