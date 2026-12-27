const locale = 'en-IN'

// "2026-01-31" alone would be read as UTC and could show the previous day
export const formatDate = (date) =>
  new Date(date.length === 10 ? `${date}T00:00` : date).toLocaleDateString(locale, {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  })

export const formatTime = (time) =>
  new Date(`2000-01-01T${time}`).toLocaleTimeString(locale, { hour: 'numeric', minute: '2-digit' })

/** "2026-01" becomes "Jan" */
export const formatMonth = (month) =>
  new Date(`${month}-01T00:00`).toLocaleDateString(locale, { month: 'short' })

export const formatMoney = (amount) =>
  new Intl.NumberFormat(locale, { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(amount)

/** Today as YYYY-MM-DD in local time, for date inputs */
export const todayIso = () => new Date().toLocaleDateString('en-CA')
