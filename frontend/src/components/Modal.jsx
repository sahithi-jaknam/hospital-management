import { useEffect, useId, useRef } from 'react'
import { X } from 'lucide-react'

/** The native dialog handles focus and the Escape key. footer: usually Cancel and a main Button. */
export default function Modal({ open, title, onClose, footer, children }) {
  const ref = useRef(null)
  const titleId = useId()

  useEffect(() => {
    if (!open) return
    const dialog = ref.current
    dialog.showModal()
    return () => dialog.close()
  }, [open])

  if (!open) return null
  return (
    <dialog
      ref={ref}
      className="modal"
      aria-labelledby={titleId}
      onCancel={(e) => {
        e.preventDefault()
        onClose()
      }}
      onMouseDown={(e) => e.target === ref.current && onClose()}
    >
      <div className="modal-content">
        <header className="modal-header">
          <h2 id={titleId}>{title}</h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">
            <X size={20} />
          </button>
        </header>
        <div className="modal-body">{children}</div>
        {footer && <footer className="modal-footer">{footer}</footer>}
      </div>
    </dialog>
  )
}
