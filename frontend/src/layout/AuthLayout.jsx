import { CalendarCheck, FileHeart, ShieldCheck } from 'lucide-react'
import Logo from './Logo.jsx'

const POINTS = [
  [CalendarCheck, 'Appointments with the right specialist'],
  [FileHeart, 'Prescriptions and visits in one place'],
  [ShieldCheck, 'Separate, secure access for every role'],
]

/** Split screen: brand panel on the left, form on the right. */
export default function AuthLayout({ title, subtitle, children }) {
  return (
    <div className="auth">
      <aside className="auth-brand">
        <Logo />
        <div>
          <h2>Care that runs on time.</h2>
          <p>One place for patients, doctors and hospital staff to work together.</p>
          <ul>
            {POINTS.map(([Icon, text]) => (
              <li key={text}>
                <Icon size={20} aria-hidden="true" />
                {text}
              </li>
            ))}
          </ul>
        </div>
        <svg className="auth-pulse" viewBox="0 0 600 120" preserveAspectRatio="none" aria-hidden="true">
          <path d="M0 70h150l18-22 20 22h40l22-60 30 100 24-55 14 15h90l18-20 18 20h156" />
        </svg>
      </aside>
      <main className="auth-main">
        <div className="auth-form">
          <h1>{title}</h1>
          <p className="auth-subtitle">{subtitle}</p>
          {children}
        </div>
      </main>
    </div>
  )
}
