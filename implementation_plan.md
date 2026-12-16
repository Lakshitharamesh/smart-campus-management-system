# Smart Campus Management System — Implementation Plan

## 1. Overview & Architecture

A full-stack **Smart Campus Management System (SCMS)** MVP designed for four distinct user roles, combining academic operations, smart facility booking, simulated IoT telemetry & maintenance, and campus events/access logs.

### Tech Stack
- **Backend**: Java 17+, Spring Boot 3.x (Web, Data JPA, Security, Validation, Scheduling), Maven
- **Database**: Local MySQL 8.x (configurable via `backend/src/main/resources/application.yml`, auto-seeded with demo data on startup)
- **Authentication**: Stateless JWT (`jjwt`) + Spring Security RBAC (`STUDENT`, `FACULTY`, `ADMIN`, `FACILITY_STAFF`)
- **Frontend**: React 18 (Vite) + JavaScript + Tailwind CSS + Chart.js (`react-chartjs-2`) + `qrcode.react` (for session QR display) + `lucide-react`

### Planned Directory Structure
Target project root: `C:\Users\welcome\.gemini\antigravity\scratch\smart-campus-management-system\`
```text
smart-campus-management-system/
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/smartcampus/
│       │   ├── config/          # Security, CORS, DataSeeder, Scheduling
│       │   ├── controller/      # REST controllers per module
│       │   ├── dto/             # Request/Response DTOs
│       │   ├── entity/          # JPA entities (MySQL tables)
│       │   ├── repository/      # Spring Data JPA repositories
│       │   ├── security/        # JwtUtil, JwtFilter, UserDetailsService
│       │   └── service/         # Business logic & IoT @Scheduled simulator
│       └── resources/
│           └── application.yml
└── frontend/
    ├── package.json
    ├── vite.config.js           # Proxy /api -> http://localhost:8080
    ├── tailwind.config.js
    └── src/
        ├── api/                 # Axios/fetch client with JWT interceptor
        ├── context/             # AuthContext (user, role, token, demo switcher)
        ├── components/          # Layout, Sidebar, RoleGuard, StatCard, Charts
        └── pages/
            ├── LoginPage.jsx
            ├── DashboardPage.jsx        # Role-aware overview
            ├── FacilitiesPage.jsx       # Rooms, capacity, booking & approvals
            ├── AcademicsPage.jsx        # Courses, timetable, QR/6-digit attendance
            ├── IoTAndMaintenancePage.jsx# Live polled telemetry + Chart.js + tickets
            └── EventsAndLogsPage.jsx    # Notices, Event RSVPs, Access Logs
```

---

## 2. Database Schema (MySQL)

1. **`users`**: `id`, `name`, `email`, `password_hash`, `role` (`STUDENT`, `FACULTY`, `ADMIN`, `FACILITY_STAFF`), `department`, `campus_id_code`, `created_at`
2. **`facilities`**: `id`, `name`, `building`, `room_number`, `type` (`CLASSROOM`, `LAB`, `AUDITORIUM`, `STUDY_ROOM`), `capacity`, `amenities`, `status` (`AVAILABLE`, `MAINTENANCE`)
3. **`facility_bookings`**: `id`, `facility_id`, `user_id`, `title`, `start_time`, `end_time`, `status` (`PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`), `approved_by`, `created_at`
4. **`courses`**: `id`, `code`, `title`, `faculty_id`, `facility_id`, `schedule_day`, `start_time`, `end_time`, `semester`
5. **`enrollments`**: `id`, `course_id`, `student_id`
6. **`attendance_sessions`**: `id`, `course_id`, `faculty_id`, `session_code` (6-digit), `qr_token`, `expires_at`, `created_at`
7. **`attendance_records`**: `id`, `session_id`, `student_id`, `status` (`PRESENT`, `ABSENT`, `LATE`), `marked_at`, `method` (`QR_CODE`, `MANUAL`)
8. **`iot_telemetry`**: `id`, `facility_id`, `occupancy_count`, `temperature_c`, `energy_kwh`, `lighting_on`, `hvac_status`, `alert_level` (`NORMAL`, `WARNING`, `CRITICAL`), `recorded_at`
9. **`maintenance_tickets`**: `id`, `facility_id`, `reported_by`, `assigned_to`, `title`, `description`, `priority` (`LOW`, `MEDIUM`, `HIGH`), `status` (`OPEN`, `IN_PROGRESS`, `RESOLVED`), `created_at`, `resolved_at`
10. **`campus_events`**: `id`, `title`, `description`, `location`, `event_time`, `category` (`NOTICE`, `EVENT`, `ALERT`), `created_by`, `created_at`
11. **`event_rsvps`**: `id`, `event_id`, `user_id`, `status` (`GOING`, `INTERESTED`)
12. **`access_logs`**: `id`, `user_id`, `facility_id`, `action` (`ENTRY`, `EXIT`, `DENIED`), `badge_code`, `timestamp`

---

## 3. Backend Implementation Plan (Spring Boot)

### Step 1: Project Scaffold & Configuration
- Initialize Maven `pom.xml` with `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-security`, `spring-boot-starter-validation`, `mysql-connector-j`, `jjwt-api/impl/jackson`.
- Configure `application.yml` for local MySQL (`jdbc:mysql://localhost:3306/smart_campus?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true`), JPA `ddl-auto: update`, JWT secret/expiration, and CORS for `http://localhost:5173`.

### Step 2: Security & Seeded Demo Accounts
- Implement `JwtUtil`, `JwtAuthenticationFilter`, and `SecurityConfig` with `@EnableMethodSecurity` for `@PreAuthorize` role checks.
- Build `DataSeeder` (`CommandLineRunner`) that seeds:
  - 4 demo users (one per role) with known credentials for 1-click login on the frontend.
  - Sample buildings/rooms, courses, enrollments, initial bookings, maintenance tickets, events, and access logs.

### Step 3: Core Module APIs
- **Auth (`/api/auth`)**: `POST /login`, `POST /register` (Admin or self-reg), `GET /me`.
- **Facilities & Bookings (`/api/facilities`, `/api/bookings`)**:
  - List/filter rooms by type/capacity; conflict-checked booking creation (`startTime < existingEnd && endTime > existingStart`).
  - Admin/Facility Staff approval/rejection endpoints.
- **Academics & Attendance (`/api/courses`, `/api/attendance`)**:
  - View enrolled/taught courses and weekly timetable.
  - Faculty: `POST /api/attendance/sessions` generates a time-limited 6-digit code + QR payload; `PUT /api/attendance/records/{id}` for manual override.
  - Student: `POST /api/attendance/checkin` validates code & expiry, records `PRESENT`.
- **Smart IoT Telemetry & Maintenance (`/api/iot`, `/api/tickets`)**:
  - `@Scheduled(fixedRate = 10000)` simulator updates room occupancy, temperature, energy kWh, HVAC/lighting state, and raises `WARNING`/`CRITICAL` alerts when thresholds are exceeded (e.g., high energy or over-capacity).
  - `GET /api/iot/latest` & `GET /api/iot/history/{facilityId}` for Chart.js time-series graphs.
  - Maintenance ticket CRUD & status workflow (`OPEN` → `IN_PROGRESS` → `RESOLVED`).
- **Events, Notices & Access Logs (`/api/events`, `/api/access-logs`)**:
  - Admin/Faculty post notices/events; all users RSVP.
  - Facility & Security Staff / Admin view and filter campus entry/exit/denied access logs (plus simulated badge scan endpoint).

---

## 4. Frontend Implementation Plan (React + Vite + Tailwind + Chart.js)

### Step 4: App Shell, Auth & Role-Aware Navigation
- Configure Vite + Tailwind CSS + `Chart.js` (`chart.js`, `react-chartjs-2`).
- Build `LoginPage.jsx` with standard email/password login plus **Quick Demo Login** buttons for Student, Faculty, Admin, and Facility/Security Staff.
- Build responsive sidebar layout showing role-appropriate navigation and a role-tailored `DashboardPage.jsx` with KPI cards and Chart.js summaries.

### Step 5: Module Views
- **`FacilitiesPage.jsx`**: Room cards with live occupancy badge, capacity filter, conflict-free booking modal, and Admin approval queue.
- **`AcademicsPage.jsx`**: Course list, timetable view, Faculty QR/6-digit session generator + live attendance roster with manual override, and Student check-in modal + attendance percentage chart.
- **`IoTAndMaintenancePage.jsx`**: Polls `/api/iot/latest` every 5 seconds; displays per-room temperature/occupancy/energy cards, Chart.js energy & occupancy trend charts, alert banners, and Maintenance Ticket board.
- **`EventsAndLogsPage.jsx`**: Campus noticeboard & event RSVP cards, plus searchable/filterable Security Access Logs table (and simulated badge tap trigger for testing).

---

## 5. Verification Plan
1. **Backend Build & Startup**: Run `mvn clean compile` and `mvn spring-boot:run` against local MySQL; verify schema creation and `DataSeeder` execution.
2. **API & Role Verification**: Test JWT login for all 4 roles, conflict-free booking validation, QR/6-digit attendance check-in, IoT `@Scheduled` data generation, and ticket status updates.
3. **Frontend Build & E2E Flow**: Run `npm run build` and `npm run dev` in `frontend/`; verify login, polling charts in Chart.js, and role-based UI controls across all 4 modules.
