# 🏥 AI-Powered Hospital Treatment Cost Optimizer

A full-stack Spring Boot application that recommends the best hospitals for patients based on a
weighted scoring algorithm across **Treatment Cost**, **Success Rate**, **Quality Rating**, and
**Insurance Coverage**.

---

## 📋 Table of Contents

1. [Features](#features)
2. [Tech Stack](#tech-stack)
3. [Project Structure](#project-structure)
4. [Setup & Run](#setup--run)
5. [Recommendation Algorithm](#recommendation-algorithm)
6. [API Endpoints](#api-endpoints)
7. [Database Schema](#database-schema)
8. [Screenshots / Pages](#pages)
9. [Running Tests](#running-tests)

---

## Features

| # | Feature | Description |
|---|---------|-------------|
| 1 | **User Auth** | Register, login, logout with Spring Security + BCrypt |
| 2 | **Patient Form** | Enter name, age, city, treatment, insurance, budget |
| 3 | **AI Recommendation** | Top-5 hospitals ranked by weighted scoring formula |
| 4 | **Hospital Comparison** | Radar chart side-by-side for up to 4 hospitals |
| 5 | **Cost Analysis** | Treatment cost breakdown across all hospitals |
| 6 | **Success Rate Analysis** | Visual success-rate comparison with bar charts |
| 7 | **Insurance Analysis** | Coverage % and out-of-pocket calculation |
| 8 | **Recommendation History** | Saved history with filter, sort, and re-view |
| 9 | **Dashboard** | Charts: score trends, treatment breakdown, recent activity |
| 10 | **Admin Panel** | CRUD for hospitals, treatments, insurance, and users |

---

## Tech Stack

```
Backend  : Java 17, Spring Boot 3.2, Spring Security 6, Spring Data JPA, Hibernate 6
Frontend : Thymeleaf 3, Bootstrap 5.3, Chart.js 4.4, Bootstrap Icons
Database : MySQL 8 (prod) · H2 (tests)
Build    : Maven 3.9
```

---

## Project Structure

```
src/main/java/com/hospital/optimizer/
├── HospitalOptimizerApplication.java     ← Main entry point (@SpringBootApplication)
├── algorithm/
│   ├── RecommendationEngine.java         ← Core ranking algorithm
│   └── ScoreNormalizer.java              ← Min-max normalization utilities
├── config/
│   ├── SecurityConfig.java               ← Spring Security filter chain
│   ├── AppConfig.java                    ← WebMvcConfig + AsyncConfig + DataInitializer
├── controller/
│   ├── AuthController.java               ← /auth/login, /auth/register, /auth/logout
│   ├── DashboardController.java          ← /dashboard
│   ├── PatientController.java            ← /patient/form, /patient/recommend
│   ├── RecommendationController.java     ← /recommendation/*
│   ├── HospitalController.java           ← /hospital/compare, /hospital/{id}
│   ├── AdminController.java              ← /admin/** (ROLE_ADMIN only)
│   ├── HospitalTreatmentAdminController  ← /admin/hospital-treatments/**
│   └── CompleteApiController.java        ← /api/v1/** (REST)
├── dto/
│   ├── PatientRequestDTO.java
│   ├── HospitalScoreDTO.java
│   ├── RecommendationResponseDTO.java
│   └── UserRegistrationDTO.java
├── entity/
│   ├── User.java
│   ├── PatientDetails.java
│   ├── Hospital.java
│   ├── Treatment.java
│   ├── HospitalTreatment.java
│   ├── InsuranceProvider.java
│   └── RecommendationHistory.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   ├── HospitalNotFoundException.java
│   ├── UserAlreadyExistsException.java
│   └── RecommendationException.java
├── repository/                           ← JpaRepository + custom @Query methods
└── service/
    ├── (interfaces)
    └── impl/
        ├── RecommendationServiceImpl.java
        ├── HospitalServiceImpl.java
        ├── PatientServiceImpl.java
        └── UserServiceImpl.java          ← also implements UserDetailsService

src/main/resources/
├── application.properties
├── data.sql.reference                    ← Small manual sample, NOT auto-loaded (reference only)
├── static/
│   ├── css/custom.css
│   └── js/app.js
└── templates/
    ├── auth/login.html · register.html
    ├── dashboard/index.html
    ├── patient/form.html
    ├── recommendation/results.html · history.html · session-detail.html · cost-analysis.html
    ├── hospital/compare.html · detail.html
    ├── admin/dashboard.html · hospitals.html · hospital-form.html
    │        hospital-treatment-form.html · hospital-treatment-edit.html
    │        users.html · treatments.html
    ├── fragments/layout.html             ← Shared sidebar + head fragments
    └── error/403.html · 404.html · 500.html
```

---

## Setup & Run

### Prerequisites
- Java 17+
- Maven 3.9+
- MySQL 8+

### 1. Create Database

```sql
CREATE DATABASE hospital_optimizer CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Configure application.properties

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/hospital_optimizer?useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=YOUR_PASSWORD
```

### 3. Data Seeding — Automatic

You do **not** need to load `data.sql` and you do not need to type data in
manually. On first startup, `DataSeeder`
(`src/main/java/com/hospital/optimizer/config/DataSeeder.java`) detects an
empty `hospitals` table and programmatically generates a full dataset:

- ~150 hospitals across 20 Indian cities (real hospital chains + landmark
  institutions like AIIMS, Tata Memorial, NIMHANS, plus generic city
  hospitals to fill gaps)
- ~40 treatments across 16 medical categories (Cardiology, Oncology,
  Orthopedics, Neurology, etc.) with realistic price bands
- Several thousand hospital ↔ treatment records (cost, success rate,
  duration, available slots), scaled by each hospital's quality rating
- Thousands of hospital ↔ insurance-provider links (with CGHS handled
  specially for government hospitals)
- Two ready-to-use accounts:
  - `admin` / `Admin@123` (ROLE_ADMIN)
  - `demo` / `Demo@123` (ROLE_USER)

It uses a fixed random seed, so the generated dataset is the same every
time you start from an empty database, and it only runs once — restarting
the app won't duplicate rows. To regenerate from scratch, truncate the
tables (or drop the schema) and restart.

⚠️ Change or remove the default admin/demo passwords before deploying
anywhere public.

If you'd rather load the small 12-hospital manual sample instead, you can
still run `data.sql.reference` by hand:
```bash
mysql -u root -p hospital_optimizer < src/main/resources/data.sql.reference
```
(but then delete `DataSeeder.java` or the two will conflict on next restart
if the table becomes empty again).

### 4. Build & Run

```bash
# Option A: Maven
mvn spring-boot:run

# Option B: Build JAR first
mvn clean package -DskipTests
java -jar target/hospital-optimizer-1.0.0.jar
```

### 5. Open Browser

```
http://localhost:8080
```

**Demo credentials:**
| Username | Password | Role |
|----------|----------|------|
| `demouser` | `Password@123` | USER |
| `admin` | `Password@123` | ADMIN |

---

## Recommendation Algorithm

```
Overall Score = 0.40 × SuccessScore
              + 0.30 × CostScore
              + 0.20 × QualityScore
              + 0.10 × InsuranceScore
```

### Normalization per dimension

| Dimension | Formula | Notes |
|-----------|---------|-------|
| **SuccessScore** | `successRate` (already 0–100) | Direct, no transform |
| **CostScore** | `100 × (maxCost - cost) / (maxCost - minCost)` | Inverse — lower cost = higher score |
| **QualityScore** | `(rating - 1) / 4 × 100` | Maps 1–5 → 0–100 |
| **InsuranceScore** | Tiered: ≥70% → 100 · 30–69% → 50 · <30% → 25 · none → 0 | Patient has no provider → neutral 50 |

### Edge cases handled
- **All hospitals same cost** → everyone scores 100 on cost (not a differentiator)
- **No insurance provided** → neutral 50 (no penalty for self-pay patients)
- **No city match** → automatic national fallback search
- **No candidates** → empty response with clear UI message

---

## API Endpoints

| Method | URL | Description | Auth |
|--------|-----|-------------|------|
| `GET` | `/api/v1/hospitals` | All active hospitals (optional `?city=Mumbai`) | User |
| `GET` | `/api/v1/hospitals/{id}` | Hospital detail | User |
| `GET` | `/api/v1/hospitals/{id}/treatments` | Treatments at this hospital | User |
| `GET` | `/api/v1/hospitals/{id}/insurance` | Insurance providers at this hospital | User |
| `POST` | `/api/v1/recommend` | Run recommendation (JSON body) | User |
| `GET` | `/api/v1/history` | Current user's history | User |
| `GET` | `/api/v1/compare?ids=1,2,3` | Side-by-side data for hospital IDs | User |
| `GET` | `/api/v1/cities` | All cities with hospitals | User |
| `GET` | `/api/v1/treatments` | All treatment names | User |
| `GET` | `/api/v1/insurance-providers` | All insurance provider names | User |
| `GET` | `/api/v1/cost-analysis?treatment=X&city=Y` | Cost data for chart | User |
| `GET` | `/api/v1/dashboard/stats` | User's dashboard stats | User |

### Sample POST /api/v1/recommend

```json
{
  "fullName": "Ravi Kumar",
  "age": 48,
  "city": "Mumbai",
  "treatmentType": "Cardiac Bypass Surgery",
  "insuranceProvider": "Star Health",
  "budget": 350000
}
```

---

## Database Schema

```
users                    — id, username, email, password, role, enabled, created_at
patient_details          — id, user_id(FK), full_name, age, city, treatment_type,
                           insurance_provider, budget, created_at
hospitals                — id, name, city, address, quality_rating, contact_number,
                           is_active, bed_count, established_year
treatments               — id, name, category, description
hospital_treatments      — id, hospital_id(FK), treatment_id(FK), cost, success_rate,
                           avg_duration_days, available_slots
insurance_providers      — id, hospital_id(FK), provider_name, coverage_percent, is_active
recommendation_history   — id, user_id(FK), patient_details_id(FK), hospital_id(FK),
                           overall_score, success_score, cost_score, quality_score,
                           insurance_score, rank, treatment_name, estimated_cost, created_at
```

---

## Pages

| URL | Page | Auth |
|-----|------|------|
| `/auth/login` | Login | Public |
| `/auth/register` | Register | Public |
| `/dashboard` | Dashboard with charts | User |
| `/patient/form` | New hospital search | User |
| `/recommendation/results` | Top-5 ranked hospitals | User |
| `/recommendation/history` | All past searches | User |
| `/recommendation/session/{id}` | Single session detail | User |
| `/recommendation/cost-analysis` | Cost breakdown chart | User |
| `/hospital/compare` | Side-by-side comparison | User |
| `/hospital/{id}` | Hospital detail page | User |
| `/admin` | Admin dashboard | Admin |
| `/admin/hospitals` | Manage hospitals | Admin |
| `/admin/hospital-treatments/hospital/{id}` | Manage costs/rates | Admin |
| `/admin/users` | View all users | Admin |
| `/admin/treatments` | Manage treatment catalog | Admin |

---

## Running Tests

```bash
# Run all tests (uses H2 in-memory DB)
mvn test

# Run only unit tests (no Spring context)
mvn test -Dtest=RecommendationEngineTest

# Run integration tests
mvn test -Dtest=RecommendationIntegrationTest

# Run with coverage report (add jacoco plugin)
mvn test jacoco:report
```

---

## Interview Highlights

1. **Algorithm** — Implemented a normalized weighted-score formula. Each dimension is mapped
   to 0–100 before weighting, avoiding scale bias between cost (₹ lakhs) and rating (1–5).

2. **Security** — Spring Security 6 with BCrypt-12, session management, CSRF, remember-me,
   role-based access via `@PreAuthorize`, and a custom `UserDetailsService`.

3. **Architecture** — Clean layered architecture: Controller → Service (interface) → Impl → Repository.
   Algorithm is in a separate `algorithm/` package for single-responsibility and testability.

4. **Async** — History is saved with `@Async` so the user sees results immediately without
   waiting for DB writes.

5. **Testing** — Unit tests for the pure algorithm (no Spring context), service tests with Mockito,
   controller tests with `@WebMvcTest`, and integration tests with H2 via `@ActiveProfiles("test")`.
