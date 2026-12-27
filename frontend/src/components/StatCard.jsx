/** tone: teal | navy | amber | violet */
export default function StatCard({ label, value, icon: Icon, tone = 'teal', hint }) {
  return (
    <div className="card card-hover stat-card">
      <span className={`stat-icon tone-${tone}`}>
        <Icon size={22} aria-hidden="true" />
      </span>
      <div>
        <p className="stat-label">{label}</p>
        <p className="stat-value">{value}</p>
        {hint && <p className="stat-hint">{hint}</p>}
      </div>
    </div>
  )
}
