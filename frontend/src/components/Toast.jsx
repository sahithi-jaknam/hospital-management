import { createContext, useCallback, useContext, useMemo, useState } from 'react'
import { CircleAlert, CircleCheck, Info, X } from 'lucide-react'

const ToastContext = createContext(null)
const ICONS = { success: CircleCheck, error: CircleAlert, info: Info }
let nextId = 1

/** const toast = useToast(); toast.success('Saved'); toast.error(error.message) */
export const useToast = () => useContext(ToastContext)

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const dismiss = useCallback((id) => setToasts((list) => list.filter((t) => t.id !== id)), [])

  const toast = useMemo(() => {
    const show = (type) => (message) => {
      const id = nextId++
      setToasts((list) => [...list, { id, type, message }])
      setTimeout(() => dismiss(id), 5000)
    }
    return { success: show('success'), error: show('error'), info: show('info') }
  }, [dismiss])

  return (
    <ToastContext.Provider value={toast}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map(({ id, type, message }) => {
          const Icon = ICONS[type]
          return (
            <div key={id} className={`toast toast-${type}`}>
              <Icon size={20} aria-hidden="true" />
              <span>{message}</span>
              <button type="button" className="icon-btn" onClick={() => dismiss(id)} aria-label="Dismiss">
                <X size={16} />
              </button>
            </div>
          )
        })}
      </div>
    </ToastContext.Provider>
  )
}
