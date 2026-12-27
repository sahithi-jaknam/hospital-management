import { useId } from 'react'

/** Labelled field. as: input | select | textarea (pass options as children for select). */
export default function Input({ label, error, hint, icon: Icon, as: Field = 'input', trailing, className = '', ...props }) {
  const id = useId()
  const note = error || hint
  return (
    <div className={`field ${error ? 'field-invalid' : ''} ${className}`}>
      {label && <label htmlFor={id}>{label}</label>}
      <div className={`field-box ${Icon ? 'has-icon' : ''} ${trailing ? 'has-trailing' : ''}`}>
        {Icon && <Icon className="field-icon" size={18} aria-hidden="true" />}
        <Field
          id={id}
          className="field-control"
          aria-invalid={Boolean(error)}
          aria-describedby={note ? `${id}-note` : undefined}
          {...props}
        />
        {trailing}
      </div>
      {note && (
        <p id={`${id}-note`} className="field-note" role={error ? 'alert' : undefined}>
          {note}
        </p>
      )}
    </div>
  )
}
