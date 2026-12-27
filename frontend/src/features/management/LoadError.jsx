import { ServerOff } from 'lucide-react'
import { Button, Card, EmptyState } from '../../components'

export default function LoadError({ title, error, onRetry }) {
  return (
    <Card>
      <EmptyState
        icon={ServerOff}
        title={title}
        message={error.message}
        action={<Button onClick={onRetry}>Try again</Button>}
      />
    </Card>
  )
}
