/** variant: primary | secondary | danger | ghost. size: md | sm */
export default function Button({
  variant = 'primary',
  size = 'md',
  icon: Icon,
  loading = false,
  disabled = false,
  type = 'button',
  className = '',
  children,
  ...props
}) {
  return (
    <button
      type={type}
      className={`btn btn-${variant} btn-${size} ${className}`}
      disabled={disabled || loading}
      aria-busy={loading}
      {...props}
    >
      {loading ? <span className="spinner spinner-sm" /> : Icon && <Icon size={size === 'sm' ? 15 : 18} />}
      {children}
    </button>
  )
}
