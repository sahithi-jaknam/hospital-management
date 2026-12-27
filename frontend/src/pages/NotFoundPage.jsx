import { Link } from 'react-router-dom'
import { SearchX } from 'lucide-react'
import { Card, EmptyState } from '../components'

export default function NotFoundPage() {
  return (
    <Card>
      <EmptyState
        icon={SearchX}
        title="Page not found"
        message="This page does not exist, or your account cannot open it."
        action={
          <Link className="btn btn-primary btn-md" to="/">
            Back to overview
          </Link>
        }
      />
    </Card>
  )
}
