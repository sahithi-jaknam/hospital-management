export default function Card({ title, subtitle, action, hover = false, className = '', children }) {
  return (
    <section className={`card ${hover ? 'card-hover' : ''} ${className}`}>
      {(title || action) && (
        <header className="card-header">
          <div>
            <h2>{title}</h2>
            {subtitle && <p>{subtitle}</p>}
          </div>
          {action}
        </header>
      )}
      {children}
    </section>
  )
}
