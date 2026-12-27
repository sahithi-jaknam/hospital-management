# Plan: Smart Hospital Management System

The shared foundation is built: login, roles, data models, sample data, layout and UI components.
Six features remain. Each one can be built on its own, in any order, because each owns its files.

## Rules for every feature

1. **Edit only the files your feature owns** (listed below). New files go inside your own folders.
2. **Never edit shared files or another feature's files.** Everything not in a feature folder is shared, including models, repositories, `SecurityConfig`, `DataSeeder`, `App.jsx`, `features/index.js`, `components/`, `styles/`, `pom.xml` and `package.json`.
3. If a shared file really has to change, stop and agree on it as a separate change first.
4. Do not import from another feature. The one exception is `AvailabilityService` (see features 1 and 6).

| Feature | Backend: `backend/src/main/java/com/hospital/feature/` | Tests: `backend/src/test/java/com/hospital/feature/` | Frontend: `frontend/src/features/` |
|---|---|---|---|
| 1 Booking | `booking/` | `booking/` | `booking/` |
| 2 Schedule | `schedule/` | `schedule/` | `schedule/` |
| 3 Management | `management/` | `management/` | `management/` |
| 4 Records | `records/` | `records/` | `records/` |
| 5 Consultation | `consultation/` | `consultation/` | `consultation/` |
| 6 Operations | `operations/` | `operations/` | `operations/` |

## Shared foundation (done)

### APIs

| Method and path | Access | Purpose |
|---|---|---|
| POST `/api/auth/register` | Public | `{fullName, email, password, phone, dateOfBirth}`; always creates a PATIENT; returns `{token, user}` |
| POST `/api/auth/login` | Public | `{email, password}`; returns `{token, user}` |
| GET `/api/auth/me` | Logged in | `{id, fullName, email, role}` |
| GET `/api/overview` | Logged in | Home page numbers, limited to what the user may see |

### Backend conventions

- **Access** is by URL: `/api/patient/**` is PATIENT, `/api/doctor/**` is DOCTOR, `/api/admin/**` is ADMIN. Using the right prefix is enough.
- **Current user:** add `@AuthenticationPrincipal User user` to a controller method. For a doctor's profile use `doctorRepository.findByUserId(user.getId())`.
- **Ownership:** a role is not enough. When an ID comes from the URL or body, check that the record belongs to the current user, and answer 404 if it does not.
- **Errors:** throw `new ResponseStatusException(HttpStatus.CONFLICT, "Message for the user")`. Put `@Valid` on request bodies. Every handled error is `{message, fieldErrors}`.
- **Responses** are records inside your feature package. Never return an entity: `User` contains the password hash.
- **Extra queries:** if a shared repository lacks one, add your own interface in your package with your feature name in front, such as `BookingAppointmentRepository extends JpaRepository<Appointment, Long>`.
- **Writes** to more than one table go in a `@Transactional` service method.
- **Formats:** dates are `YYYY-MM-DD`, times are `HH:mm:ss`, months are `YYYY-MM`.

### Data rules

- An appointment is one 30-minute slot (`Appointment.SLOT_MINUTES`) starting on the hour or half hour.
- `Appointment.slotKey` is a unique column that stops double booking even when two requests arrive together. It is maintained automatically; cancelling frees the slot.
- `WorkingHours` has one row per working day. No row means a day off.
- `LeaveRequest` dates include both ends. Only APPROVED leave blocks booking.
- `Payment` is created as PENDING when an appointment is booked. The amount is the treatment price, or the doctor's consultation fee if there is no treatment.
- A user with `active = false` cannot log in and must not be offered for booking.

## Feature 1: Patient booking

Backend (`feature/booking/`): `BookingController.java`, `BookingService.java`, `AvailabilityService.java`
Frontend (`features/booking/`): `index.jsx`, `DoctorsPage.jsx`, `TreatmentsPage.jsx`, `BookAppointmentPage.jsx`

| Method and path | Purpose |
|---|---|
| GET `/api/patient/doctors?search=&department=` | Active doctors; search matches name or specialization |
| GET `/api/patient/treatments?search=&department=` | Treatments |
| GET `/api/patient/doctors/{id}/slots?date=` | Free start times on that day |
| POST `/api/patient/appointments` | `{doctorId, treatmentId?, date, startTime, reason}`; 201, or 409 if the slot is not free |

- Implement `AvailabilityService.requireAvailable(doctorId, date, startTime)`: in the future, on a slot boundary, inside working hours, not on approved leave, not already booked, doctor active. **Do not change its signature**, because feature 6 calls it.
- A chosen treatment must belong to the doctor's department.
- Save the appointment and its PENDING payment in one transaction.
- Tests: double booking, outside working hours, day off, approved leave, past time.

## Feature 2: Doctor schedule

Backend (`feature/schedule/`): `ScheduleController.java`, `ScheduleService.java`
Frontend (`features/schedule/`): `index.jsx`, `WorkingHoursPage.jsx`, `LeavePage.jsx`

| Method and path | Purpose |
|---|---|
| GET `/api/doctor/working-hours` | The doctor's week |
| PUT `/api/doctor/working-hours` | `[{dayOfWeek, startTime, endTime}]`; replaces the week, and missing days become days off |
| GET `/api/doctor/leave-requests` | Own requests with status and admin note |
| POST `/api/doctor/leave-requests` | `{startDate, endDate, reason}`; created as PENDING |
| DELETE `/api/doctor/leave-requests/{id}` | Withdraw an own request while it is PENDING |

- End time must be after start time, both on the hour or half hour. Leave must start today or later and not overlap another pending or approved request.
- Update existing `WorkingHours` rows instead of deleting and re-inserting them; otherwise the unique constraint on doctor and day fails.
- The two-day monthly limit is enforced on approval (feature 6). The page should mention it.

## Feature 3: Admin management

Backend (`feature/management/`): `ManagementController.java`, `ManagementService.java`
Frontend (`features/management/`): `index.jsx`, `DoctorsPage.jsx`, `DepartmentsPage.jsx`, `DoctorVisitsPage.jsx`

| Method and path | Purpose |
|---|---|
| GET `/api/admin/doctors` | All doctors, including inactive |
| POST `/api/admin/doctors` | Creates the DOCTOR user and profile; 409 if the email is used |
| PUT `/api/admin/doctors/{id}` | Update profile details |
| PUT `/api/admin/doctors/{id}/active` | `{active}`; deactivate or reactivate |
| GET `/api/admin/dashboards/departments` | Per department: doctors, completed visits, paid revenue |
| GET `/api/admin/dashboards/doctor-visits?from=&to=` | Completed visits per doctor |

- Never delete a doctor, because past visits refer to them. Deactivate instead.
- Store emails in lower case and hash the password with the shared `PasswordEncoder`.

## Feature 4: Patient records

Backend (`feature/records/`): `RecordsController.java`, `RecordsService.java`
Frontend (`features/records/`): `index.jsx`, `PrescriptionsPage.jsx`, `PaymentsPage.jsx`

| Method and path | Purpose |
|---|---|
| GET `/api/patient/prescriptions` | Own prescriptions, newest first |
| GET `/api/patient/payments` | Own payments |
| POST `/api/patient/payments/{id}/pay` | `{method}`; marks a PENDING payment PAID and returns the mock reference |

- Payments are mock: never ask for or store card numbers. Paying twice, or paying for a cancelled appointment, returns 409.

## Feature 5: Doctor consultation

Backend (`feature/consultation/`): `ConsultationController.java`, `ConsultationService.java`
Frontend (`features/consultation/`): `index.jsx`, `TodayPage.jsx`, `PastAppointmentsPage.jsx`

| Method and path | Purpose |
|---|---|
| GET `/api/doctor/appointments/today` | Today's appointments in time order |
| GET `/api/doctor/appointments/past` | Earlier appointments, newest first |
| GET `/api/doctor/patients/{patientId}/history` | A patient's completed visits and prescriptions |
| POST `/api/doctor/appointments/{id}/prescription` | `{diagnosis, medicines, notes}`; saves it and marks the appointment COMPLETED |

- History is only for patients who have an appointment with this doctor; otherwise 404.
- One prescription per appointment, only for the doctor's own BOOKED appointments dated today or earlier; otherwise 409.

## Feature 6: Admin operations

Backend (`feature/operations/`): `OperationsController.java`, `OperationsService.java`
Frontend (`features/operations/`): `index.jsx`, `LeaveApprovalsPage.jsx`, `ReschedulePage.jsx`

| Method and path | Purpose |
|---|---|
| GET `/api/admin/leave-requests?status=` | Requests to review |
| POST `/api/admin/leave-requests/{id}/approve` | `{adminNote?}`; 409 if it breaks the monthly limit |
| POST `/api/admin/leave-requests/{id}/reject` | `{adminNote?}` |
| GET `/api/admin/appointments?from=&to=` | Appointments to reschedule |
| PUT `/api/admin/appointments/{id}/reschedule` | `{date, startTime}`; same doctor, only BOOKED appointments |

- **Monthly limit:** at most 2 approved leave days per doctor per calendar month. Count days, not requests, and split a leave that crosses two months.
- Only PENDING requests can be decided. If the doctor has bookings on those days, tell the admin so they can reschedule them.
- Rescheduling calls `AvailabilityService.requireAvailable(...)`. **Until feature 1 is built it answers 501**, so replace it with a mock in tests. Do not copy the rules.
- Tests: a third day in a month is refused, a leave crossing two months, rescheduling to a taken slot.

## UI rules

- **Pages:** replace `ComingSoon` with your page. Start with `PageHeader`, then put content in `Card`. To add a page, add an entry to your `index.jsx`; the sidebar link and route appear by themselves. Routes end in `/*`, so a page can have sub-pages.
- **Components:** use the shared ones from `../../components`: `Button`, `Input`, `Card`, `StatCard`, `Table`, `StatusBadge`, `Modal`, `Toast` (`useToast`), `Loader`, `EmptyState`, `PageHeader`. Do not build your own versions.
- **Data:** use `useApi(path)` to load and `api.post/put/delete` to save. Never call `fetch` directly.
- **States:** every page that loads data shows `Loader`, an error with a "Try again" button, and an `EmptyState`.
- **Forms:** use `useForm`. Show messages next to the field and set `loading` on the submit button. After saving, show a toast. Confirm destructive actions in a `Modal`.
- **Styles:** use the variables in `styles/variables.css`; no hard-coded colors. If you need extra CSS, add one file in your feature folder, import it in your page, and start every class with your feature name, such as `.booking-slot`.
- **Color:** teal is for main actions, navy for the frame. Green, amber and red only mean status, and always come with text, as in `StatusBadge`.
- **Charts:** use recharts with the settings in `lib/chartTheme.js`. Take `chartColors` in order, use one axis, always add a tooltip, and add a legend for two or more series. Use one color when bars only compare amounts.
- **Icons:** lucide-react only. A button with only an icon needs an `aria-label`.
- **Dates and money:** use the helpers in `lib/format.js`. In a table, wrap them in `<span className="nowrap">`.
- **Mobile:** check at 375 px wide. Nothing may scroll sideways.
- **Wording:** short and plain. Name the action on the button: "Book appointment", not "Submit".

## Done means

`./mvnw verify` and `npm run build` pass, the feature's rules have tests, and only its own files changed.
