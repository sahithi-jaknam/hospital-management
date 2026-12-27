import Card from './Card.jsx'
import EmptyState from './EmptyState.jsx'
import PageHeader from './PageHeader.jsx'

/** Shown by pages whose feature is not built yet. */
export default function ComingSoon({ title, icon, message }) {
  return (
    <>
      <PageHeader title={title} />
      <Card>
        <EmptyState icon={icon} title="Coming soon" message={message} />
      </Card>
    </>
  )
}
