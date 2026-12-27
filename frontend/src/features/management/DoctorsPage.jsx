import { useState } from 'react'
import { Pencil, Plus, Search, SearchX, Stethoscope } from 'lucide-react'
import { api } from '../../api/client.js'
import { useApi } from '../../api/useApi.js'
import { Button, Card, EmptyState, Input, Loader, Modal, PageHeader, Table, useToast } from '../../components'
import { formatMoney } from '../../lib/format.js'
import ActiveBadge from './ActiveBadge.jsx'
import DoctorForm from './DoctorForm.jsx'
import LoadError from './LoadError.jsx'
import './management.css'

const NO_FILTERS = { search: '', department: '', status: '' }

function matches(doctor, { search, department, status }) {
  const text = `${doctor.fullName} ${doctor.specialization} ${doctor.email}`.toLowerCase()
  return (
    text.includes(search.trim().toLowerCase()) &&
    (!department || doctor.department === department) &&
    (!status || doctor.active === (status === 'active'))
  )
}

export default function DoctorsPage() {
  const toast = useToast()
  const { data: doctors, error, reload } = useApi('/admin/doctors')
  const [filters, setFilters] = useState(NO_FILTERS)
  const [editing, setEditing] = useState(null) // null, 'new' or a doctor
  const [deactivating, setDeactivating] = useState(null)
  const [savingId, setSavingId] = useState(null)

  const filterField = (name) => ({
    value: filters[name],
    onChange: (e) => {
      const { value } = e.target
      setFilters((f) => ({ ...f, [name]: value }))
    },
  })

  const setActive = async (doctor, active) => {
    setSavingId(doctor.id)
    try {
      await api.put(`/admin/doctors/${doctor.id}/active`, { active })
      toast.success(`${doctor.fullName} is now ${active ? 'active' : 'inactive'}`)
      reload()
    } catch (e) {
      toast.error(e.message)
    } finally {
      setSavingId(null)
      setDeactivating(null)
    }
  }

  const onSaved = (doctor, isNew) => {
    setEditing(null)
    toast.success(isNew ? `${doctor.fullName} was added` : `${doctor.fullName} was updated`)
    reload()
  }

  const columns = [
    {
      key: 'fullName',
      header: 'Doctor',
      render: (d) => (
        <div className="management-text">
          <strong>{d.fullName}</strong>
          <small>{d.specialization}</small>
        </div>
      ),
    },
    { key: 'department', header: 'Department', render: (d) => <span className="management-text">{d.department}</span> },
    {
      key: 'email',
      header: 'Contact',
      render: (d) => (
        <div className="management-text">
          {d.email}
          <small>{d.phone}</small>
        </div>
      ),
    },
    { key: 'consultationFee', header: 'Fee', render: (d) => <span className="nowrap">{formatMoney(d.consultationFee)}</span> },
    { key: 'upcomingAppointments', header: 'Upcoming' },
    { key: 'active', header: 'Status', render: (d) => <ActiveBadge active={d.active} /> },
    {
      key: 'actions',
      header: 'Actions',
      render: (d) => (
        <div className="management-actions">
          <Button variant="secondary" size="sm" icon={Pencil} aria-label={`Edit ${d.fullName}`} onClick={() => setEditing(d)}>
            Edit
          </Button>
          <Button
            variant="ghost"
            size="sm"
            aria-label={`${d.active ? 'Deactivate' : 'Reactivate'} ${d.fullName}`}
            loading={savingId === d.id && !d.active}
            onClick={() => (d.active ? setDeactivating(d) : setActive(d, true))}
          >
            {d.active ? 'Deactivate' : 'Reactivate'}
          </Button>
        </div>
      ),
    },
  ]

  const addButton = (
    <Button icon={Plus} onClick={() => setEditing('new')}>
      Add doctor
    </Button>
  )
  const departments = [...new Set((doctors ?? []).map((d) => d.department))].sort()
  const rows = (doctors ?? []).filter((d) => matches(d, filters))
  const closeDeactivate = () => savingId === null && setDeactivating(null)

  // Keep showing the list while it refreshes after a save
  let content = <Loader label="Loading doctors" />
  if (error) {
    content = <LoadError title="Could not load doctors" error={error} onRetry={reload} />
  } else if (doctors?.length === 0) {
    content = (
      <Card>
        <EmptyState icon={Stethoscope} title="No doctors yet" message="Add the first doctor to get started." action={addButton} />
      </Card>
    )
  } else if (doctors) {
    content = (
      <Card>
        <div className="management-filters">
          <Input label="Search" type="search" icon={Search} placeholder="Name, specialization or email" {...filterField('search')} />
          <Input label="Department" as="select" {...filterField('department')}>
            <option value="">All departments</option>
            {departments.map((d) => (
              <option key={d}>{d}</option>
            ))}
          </Input>
          <Input label="Status" as="select" {...filterField('status')}>
            <option value="">All</option>
            <option value="active">Active</option>
            <option value="inactive">Inactive</option>
          </Input>
        </div>
        {rows.length > 0 ? (
          <Table columns={columns} rows={rows} />
        ) : (
          <EmptyState
            icon={SearchX}
            title="No doctors match"
            message="Try a different search or filter."
            action={
              <Button variant="secondary" onClick={() => setFilters(NO_FILTERS)}>
                Clear filters
              </Button>
            }
          />
        )}
      </Card>
    )
  }

  return (
    <>
      <PageHeader title="Doctors" subtitle="Add doctors, update their details and control who can log in." action={addButton} />
      {content}

      {editing && (
        <DoctorForm
          doctor={editing === 'new' ? null : editing}
          departments={departments}
          onClose={() => setEditing(null)}
          onSaved={onSaved}
        />
      )}

      <Modal
        open={deactivating !== null}
        title="Deactivate doctor?"
        onClose={closeDeactivate}
        footer={
          <>
            <Button variant="secondary" onClick={closeDeactivate} disabled={savingId !== null}>
              Cancel
            </Button>
            <Button variant="danger" loading={savingId !== null} onClick={() => setActive(deactivating, false)}>
              Deactivate doctor
            </Button>
          </>
        }
      >
        {deactivating && (
          <>
            <p>
              {deactivating.fullName} will be logged out and patients can no longer book them. Past visits are kept, and
              you can reactivate them at any time.
            </p>
            {deactivating.upcomingAppointments > 0 && (
              <p className="management-note">
                Upcoming appointments that will stay booked: {deactivating.upcomingAppointments}. Sort these out before
                you deactivate.
              </p>
            )}
          </>
        )}
      </Modal>
    </>
  )
}
