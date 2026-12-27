import { CircleCheck, CircleX } from 'lucide-react'

/** StatusBadge has no entry for doctor accounts, so this uses its shared badge styles. */
export default function ActiveBadge({ active }) {
  const Icon = active ? CircleCheck : CircleX
  return (
    <span className={`badge ${active ? 'badge-success' : 'badge-danger'}`}>
      <Icon size={13} aria-hidden="true" />
      {active ? 'Active' : 'Inactive'}
    </span>
  )
}
