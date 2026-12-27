import { Building2, ChartColumn, Stethoscope } from 'lucide-react'
import DoctorsPage from './DoctorsPage.jsx'
import DepartmentsPage from './DepartmentsPage.jsx'
import DoctorVisitsPage from './DoctorVisitsPage.jsx'

/** Pages this feature adds under /admin. Add an entry to add a page and its sidebar link. */
export default [
  { path: 'doctors', label: 'Doctors', icon: Stethoscope, element: <DoctorsPage /> },
  { path: 'departments', label: 'Departments', icon: Building2, element: <DepartmentsPage /> },
  { path: 'doctor-visits', label: 'Doctor visits', icon: ChartColumn, element: <DoctorVisitsPage /> },
]
