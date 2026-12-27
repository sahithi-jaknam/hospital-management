export default function Loader({ label = 'Loading', fullPage = false }) {
  return (
    <div className={fullPage ? 'loader full-page' : 'loader'} role="status">
      <span className="spinner" />
      <span>{label}…</span>
    </div>
  )
}
