import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, getToken, setToken } from '../api/client.js'
import { Button, EmptyState, Loader, useToast } from '../components'
import { ServerOff } from 'lucide-react'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [status, setStatus] = useState(getToken() ? 'loading' : 'ready')
  const toast = useToast()

  const logout = useCallback(() => {
    setToken(null)
    setUser(null)
  }, [])

  const restoreSession = useCallback(() => {
    setStatus('loading')
    api.get('/auth/me').then(
      (me) => {
        setUser(me)
        setStatus('ready')
      },
      // On 401 the listener below has already logged out; otherwise keep the token and offer a retry
      (error) => setStatus(error.status === 401 ? 'ready' : 'offline'),
    )
  }, [])

  useEffect(() => {
    const onExpired = () => {
      // Several requests can fail together: only announce it once
      if (!getToken()) return
      logout()
      toast.info('Your session has ended. Please log in again.')
    }
    window.addEventListener('session-expired', onExpired)
    return () => window.removeEventListener('session-expired', onExpired)
  }, [logout, toast])

  useEffect(() => {
    if (getToken()) restoreSession()
  }, [restoreSession])

  const authenticate = async (path, body) => {
    const { token, user } = await api.post(path, body)
    setToken(token)
    setUser(user)
  }

  const value = {
    user,
    login: (body) => authenticate('/auth/login', body),
    register: (body) => authenticate('/auth/register', body),
    logout,
  }

  if (status === 'loading') return <Loader fullPage label="Loading your workspace" />
  if (status === 'offline') {
    return (
      <div className="full-page">
        <EmptyState
          icon={ServerOff}
          title="Cannot reach the server"
          message="Check that the backend is running, then try again."
          action={<Button onClick={restoreSession}>Try again</Button>}
        />
      </div>
    )
  }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
