# Smart Campus Management System

A full-stack Smart Campus Management System built with **React (Vite, JavaScript, Tailwind CSS, Chart.js)**, **Java Spring Boot (Spring Security + JWT + Spring Data JPA)**, and **MySQL**.

## Architecture & Modules
- **Authentication & RBAC (JWT)**: `ADMIN`, `FACULTY`, `STUDENT`, `FACILITY_STAFF`
- **Smart Classrooms & Facility Booking**: Room catalog, capacity info, conflict-free booking validation, and Admin/Facility Staff approval workflow.
- **Academic & Attendance Management**: Courses, weekly schedules, Faculty QR / 6-digit attendance session generator + manual override, and Student check-in.
- **Smart IoT Telemetry & Maintenance**: Spring Boot `@Scheduled` IoT simulator (10s interval), React 5-second REST polling with Chart.js trend visualizations, and Maintenance Ticket tracking.
- **Campus Events, Notices & Access Logs**: Announcements, event RSVPs, and security badge access logs with simulated badge tap testing.

---

## Local Development Setup

### 1. MySQL Database
Ensure MySQL 8.x is running on `localhost:3306`. The backend automatically creates `smart_campus` if `createDatabaseIfNotExist=true` is in `DB_URL` (or create it manually: `CREATE DATABASE IF NOT EXISTS smart_campus;`).

### 2. Backend (`backend/`)
Copy `backend/.env.example` values into your shell environment (never commit real secrets):
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/smart_campus?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-local-mysql-password"
$env:JWT_SECRET="your-strong-random-jwt-secret-at-least-32-characters"
$env:CORS_ALLOWED_ORIGINS="http://localhost:5173"
$env:SEED_DEMO_DATA="true"
$env:DEMO_USER_PASSWORD="your-demo-password"

cd backend
mvn spring-boot:run
```
Backend runs on `http://localhost:8080` (health check: `GET /api/health`).

### 3. Frontend (`frontend/`)
```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```
Frontend runs on `http://localhost:5173` (Vite proxies `/api` to `http://localhost:8080`).

---

## Production Deployment Guide

### Step 1: Cloud MySQL Database (Aiven / Railway / TiDB Cloud / AWS RDS)
1. Provision a MySQL 8.x instance and create database `smart_campus`.
2. Note your JDBC URL, username, and password. For TLS-enabled cloud MySQL:
   ```text
   jdbc:mysql://<HOST>:<PORT>/smart_campus?useSSL=true&requireSSL=true&serverTimezone=UTC
   ```

### Step 2: Backend on Render or Railway
1. Create a new **Web Service** pointing to the `backend/` root directory.
2. **Build Command**: `mvn clean package -DskipTests`
3. **Start Command**: `java -jar target/smart-campus-backend-1.0.0.jar`
4. **Health Check Path**: `/api/health`
5. **Environment Variables**:
   - `DB_URL`: Your Cloud MySQL JDBC URL
   - `DB_USERNAME`: Cloud MySQL username
   - `DB_PASSWORD`: Cloud MySQL password
   - `JWT_SECRET`: Strong random string (32+ characters)
   - `CORS_ALLOWED_ORIGINS`: Your Vercel URL (e.g. `https://smart-campus.vercel.app,https://*.vercel.app`)
   - `SEED_DEMO_DATA`: `false` (or `true` with `DEMO_USER_PASSWORD` set if you want initial demo accounts)

### Step 3: Frontend on Vercel
1. Import the repository in **Vercel** and set the **Root Directory** to `frontend`.
2. **Framework Preset**: `Vite` (`npm run build`, output directory `dist`).
3. `frontend/vercel.json` is already configured for SPA client-side routing.
4. **Environment Variables**:
   - `VITE_API_BASE_URL`: `https://<your-backend-domain>/api`
5. Redeploy after setting `VITE_API_BASE_URL`, then update `CORS_ALLOWED_ORIGINS` on your backend if needed.
