import { useEffect, useState } from 'react'
import { Building2, Search, SearchX, ServerOff } from 'lucide-react'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, PageHeader } from '../../components'
import './booking.css'

/** Searchable card grid used by the doctors and treatments pages. */
export default function CatalogPage({ title, subtitle, path, searchLabel, noun, renderItem }) {
  const [search, setSearch] = useState('')
  const [department, setDepartment] = useState('')
  const [query, setQuery] = useState('')

  // Wait for a pause in typing before asking the server
  useEffect(() => {
    const timer = setTimeout(() => setQuery(search.trim()), 300)
    return () => clearTimeout(timer)
  }, [search])

  const all = useApi(path)
  const results = useApi(`${path}?${new URLSearchParams({ search: query, department })}`)
  const departments = [...new Set((all.data ?? []).map((item) => item.department))].sort()

  const clear = () => {
    setSearch('')
    setQuery('')
    setDepartment('')
  }
  const reload = () => {
    all.reload()
    results.reload()
  }

  const renderResults = () => {
    if (results.error) {
      return (
        <Card>
          <EmptyState
            icon={ServerOff}
            title={`Could not load ${noun}s`}
            message={results.error.message}
            action={<Button onClick={reload}>Try again</Button>}
          />
        </Card>
      )
    }
    if (results.loading) return <Loader label={`Loading ${noun}s`} />
    if (results.data.length === 0) {
      const filtered = query || department
      return (
        <Card>
          <EmptyState
            icon={SearchX}
            title={`No ${noun}s found`}
            message={filtered ? 'Try another word or department.' : 'Please check back later.'}
            action={
              filtered && (
                <Button variant="secondary" onClick={clear}>
                  Clear filters
                </Button>
              )
            }
          />
        </Card>
      )
    }
    return (
      <>
        <p className="booking-count" role="status">
          {results.data.length} {noun}
          {results.data.length === 1 ? '' : 's'}
        </p>
        <div className="booking-grid">{results.data.map(renderItem)}</div>
      </>
    )
  }

  return (
    <>
      <PageHeader title={title} subtitle={subtitle} />
      <div className="booking-filters">
        <Input
          label={searchLabel}
          type="search"
          icon={Search}
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <Input
          label="Department"
          as="select"
          icon={Building2}
          value={department}
          onChange={(e) => setDepartment(e.target.value)}
        >
          <option value="">All departments</option>
          {departments.map((name) => (
            <option key={name}>{name}</option>
          ))}
        </Input>
      </div>
      {renderResults()}
    </>
  )
}
