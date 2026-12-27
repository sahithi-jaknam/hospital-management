import { useEffect, useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { LayoutDashboard, LogOut, Menu } from 'lucide-react'
import { useAuth } from '../context/AuthContext.jsx'
import { pagesByRole } from '../features'
import Logo from './Logo.jsx'

const ROLE_LABELS = { PATIENT: 'Patient', DOCTOR: 'Doctor', ADMIN: 'Administrator' }

const initials = (name) =>
  name
    .replace(/^Dr\.?\s+/i, '')
    .split(/\s+/)
    .slice(0, 2)
    .map((word) => word[0].toUpperCase())
    .join('')

export default function AppLayout() {
  const { user, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const { pathname } = useLocation()

  useEffect(() => {
    setMenuOpen(false)
    window.scrollTo(0, 0)
  }, [pathname])

  useEffect(() => {
    if (!menuOpen) return
    const onKey = (e) => e.key === 'Escape' && setMenuOpen(false)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [menuOpen])

  const home = `/${user.role.toLowerCase()}`
  const links = [
    { to: home, label: 'Overview', icon: LayoutDashboard, end: true },
    ...pagesByRole[user.role].map(({ path, label, icon }) => ({ to: `${home}/${path}`, label, icon })),
  ]

  return (
    <div className="shell">
      <aside id="sidebar" className={`sidebar ${menuOpen ? 'open' : ''}`}>
        <Logo />
        <nav aria-label="Main">
          {links.map(({ to, label, icon: Icon, end }) => (
            <NavLink key={to} to={to} end={end} className="nav-link">
              <Icon size={19} aria-hidden="true" />
              {label}
            </NavLink>
          ))}
        </nav>
        <button type="button" className="nav-link" onClick={logout}>
          <LogOut size={19} aria-hidden="true" />
          Log out
        </button>
      </aside>
      {menuOpen && <div className="backdrop" onClick={() => setMenuOpen(false)} />}

      <div className="shell-main">
        <header className="topbar">
          <button
            type="button"
            className="icon-btn menu-btn"
            onClick={() => setMenuOpen(true)}
            aria-label="Open menu"
            aria-expanded={menuOpen}
            aria-controls="sidebar"
          >
            <Menu size={22} />
          </button>
          <p className="topbar-date">
            {new Date().toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' })}
          </p>
          <div className="topbar-user">
            <div>
              <strong>{user.fullName}</strong>
              <span>{ROLE_LABELS[user.role]}</span>
            </div>
            <span className="avatar" aria-hidden="true">
              {initials(user.fullName)}
            </span>
          </div>
        </header>
        <main className="page">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
