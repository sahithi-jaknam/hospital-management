import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './context/AuthContext.jsx'
import { pagesByRole } from './features'
import AppLayout from './layout/AppLayout.jsx'
import LoginPage from './pages/LoginPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'
import OverviewPage from './pages/OverviewPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'

export default function App() {
  const { user } = useAuth()

  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    )
  }

  // Only the current role's pages exist, so another role's URL shows "not found"
  const home = `/${user.role.toLowerCase()}`
  return (
    <Routes>
      <Route element={<AppLayout />}>
        <Route path={home} element={<OverviewPage />} />
        {pagesByRole[user.role].map(({ path, element }) => (
          <Route key={path} path={`${home}/${path}/*`} element={element} />
        ))}
        <Route path="*" element={<NotFoundPage />} />
      </Route>
      {['/', '/login', '/register'].map((path) => (
        <Route key={path} path={path} element={<Navigate to={home} replace />} />
      ))}
    </Routes>
  )
}
