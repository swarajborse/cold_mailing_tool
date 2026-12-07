# FounderReach

**FounderReach** is a full-stack SaaS MVP that helps students, engineers, and job seekers discover verified Indian startups, identify their founders, understand *why* each company fits their background, and generate grounded, personalized cold outreach emails safely.

> **Truthfulness & Safety First:** FounderReach never fabricates founder names, personal emails, funding numbers, or shared connections. Missing public fields explicitly display **`Not publicly available`**, and outgoing emails are strictly restricted by backend guardrail to the configured `TEST_EMAIL` (defaulting to explicit simulated mode when SMTP is disabled).

---

## Screenshots

### Dashboard Overview
![FounderReach Dashboard Overview](screenshots/dashboard.png)

### Startup Discovery & Explainable Matching
![FounderReach Startup Discovery](screenshots/discovery.png)

### AI Cold Email Studio & Safe Test Send
![FounderReach AI Cold Email Studio](screenshots/email-composer.png)

### Outreach Tracker & Analytics
![FounderReach Outreach Tracker](screenshots/outreach-tracker.png)

---

## Key Features

- **Onboarding & Transparent Resume Extraction (PDF / DOCX):** Parses text locally via Apache PDFBox & Apache POI without inventing missing fields; supports full manual editing and shows a live profile completeness score.
- **Verified Indian Startup Database:** Pre-seeded with **34 genuine Indian startups** across Bengaluru, Chennai, Hyderabad, Mumbai, and Surat (`data/indian_startups_seed.csv`), complete with clickable source URLs, verification dates, and a CSV import workflow (`POST /api/startups/import-csv`).
- **Explainable Matching & Ranking Engine:** Weighted scoring across Skill (30%), Industry (25%), Career Interest (20%), Experience/Projects (15%), and Location (10%), normalized 0–100 with transparent human-readable explanations.
- **Company & Founder Profiles with Verification Tiers:** Displays verified public data alongside live DNS/MX domain checks (`PUBLICLY_PUBLISHED`, `MX_VALID`, `DOMAIN_VALID`, `INFERRED_UNVERIFIED`, `UNKNOWN`), explicit unverified-mailbox disclaimers, and manual contact correction.
- **Grounded Cold-Email Studio:** Provider-agnostic `EmailGenerationService` with a zero-key deterministic `RuleBasedEmailGenerationService`, optional local `OllamaEmailGenerationService`, and post-generation `EmailGroundingValidator` (80–150 word target, anti-hallucination & cliché filter).
- **Safe Test-Only Dispatch & Outreach Tracker:** Strict backend `TEST_EMAIL` guard (`403 Forbidden` for any real founder or external address), transparent `SIMULATED_NO_SMTP` mode when SMTP is off, duplicate outreach prevention per founder, and Recharts pipeline analytics.

---

## Architecture Overview

```mermaid
flowchart LR
    U[Browser / React 19 + TypeScript + Tailwind] -->|Axios + JWT Bearer| API[Spring Boot 3.5.7 REST API]
    API --> AUTH[Spring Security & JWT]
    API --> RES[Resume Parser: PDFBox + Apache POI]
    API --> MATCH[Explainable Matching Engine]
    API --> DISC[CSV Seeder & DNS/MX Verification]
    API --> EMAIL[Email Orchestrator & Grounding Validator]
    EMAIL --> RB[Rule-Based Generator]
    EMAIL -. Optional Local LLM .-> OL[Ollama /api/generate]
    EMAIL --> SAFE[TEST_EMAIL Safety Dispatch Gate]
    API --> JPA[Spring Data JPA + Flyway]
    JPA --> PG[(PostgreSQL 16 / 18)]
```

### Repository Structure

```text
founderreach/
  backend/                  # Java 21 + Spring Boot 3.5.7 Maven modular monolith
  frontend/                 # React 19 + TypeScript + Vite + Tailwind CSS + Recharts
  data/                     # indian_startups_seed.csv (34 verified Indian startups)
  docs/                     # METHODOLOGY.md (ready for Google Docs export)
  screenshots/              # UI screenshot placeholders
  .github/workflows/ci.yml  # GitHub Actions CI for backend & frontend
  docker-compose.yml        # PostgreSQL + Backend + Nginx-proxied Frontend
  .env.example              # Environment variable placeholders (no secrets)
  .gitignore
  README.md
```

---

## Technology Stack

- **Backend:** Java 21, Spring Boot 3.5.7 (Web, Data JPA, Security, Validation, Actuator, Mail), PostgreSQL + Flyway, JWT (`jjwt`), Apache PDFBox 3.0.4, Apache POI 5.4.0, Commons CSV 1.12.0, Springdoc OpenAPI/Swagger UI 2.8.6
- **Frontend:** React 19, TypeScript, Vite, Tailwind CSS, React Router, Axios, Lucide React, Recharts, React Hot Toast, Vitest + React Testing Library
- **Infrastructure:** Docker, Docker Compose, Nginx, GitHub Actions

---

## Prerequisites

- **Option A (Docker Compose):** Docker Desktop / Docker Engine + Docker Compose v2
- **Option B (Local Dev):**
  - Java 21 (JDK 21)
  - Apache Maven 3.9+
  - Node.js 20+ (tested on Node v24.19.0 / npm 11.17.0)
  - PostgreSQL 16+ running locally

---

## Environment Variables

Copy `.env.example` to `.env` before running locally or with Docker Compose:

```powershell
Copy-Item .env.example .env
```

Important variables (see `.env.example` for full list):
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: PostgreSQL JDBC URL and credentials
- `JWT_SECRET`: Random string of at least 32 characters for JWT HMAC signing
- `TEST_EMAIL`: **Required safety guard** — only email address permitted by `/api/emails/{id}/test-send`
- `SMTP_ENABLED`: Set `false` for explicit `SIMULATED_NO_SMTP` test-sends, or `true` with `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`
- `OLLAMA_ENABLED`: Set `false` by default (uses deterministic rule-based generation); set `true` if running Ollama locally (`http://localhost:11434`)

---

## Running Locally (Without Docker)

### 1. Database Setup (PostgreSQL)
Create a PostgreSQL database and user matching your `.env`:

```sql
CREATE USER founderreach WITH PASSWORD 'change_me_local_dev_password';
CREATE DATABASE founderreach OWNER founderreach;
```

Flyway runs `backend/src/main/resources/db/migration/V1__init_schema.sql` automatically on backend startup, and `StartupDataSeeder` loads the 34 startups from `seed/indian_startups_seed.csv`.

### 2. Backend Startup

```powershell
cd backend
mvn spring-boot:run
```

Backend runs on `http://localhost:8080`.
- Health check: `GET http://localhost:8080/api/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Frontend Startup

```powershell
cd frontend
npm install
npm run dev
```

Frontend runs on `http://localhost:5173` (Vite proxies `/api` requests to `http://localhost:8080`).

---

## Running with Docker Compose

Ensure Docker Desktop is running, create `.env` from `.env.example`, and launch all three services (`postgres`, `backend`, `frontend`):

```powershell
docker compose up --build
```

- Web UI: `http://localhost:5173`
- Backend API & Swagger: `http://localhost:8080/swagger-ui.html`
- PostgreSQL (Docker host port): `localhost:5433` (mapped to `5433` via `POSTGRES_HOST_PORT` to avoid colliding with any local PostgreSQL on `5432`)

---

## Sample Demo Login

A pre-populated candidate profile is initialized on startup for quick evaluation:
- **Email:** `demo@founderreach.in`
- **Password:** `DemoPass@123`

Or click **"Try Demo Account"** on the login page, or register a brand-new user account to test the PDF/DOCX resume onboarding flow from scratch.

---

## Test Execution

### Backend Tests (JUnit 5 + Spring Boot Test + MockMvc + H2 PostgreSQL Mode)

```powershell
cd backend
mvn test
```

Covers matching engine scoring, rule-based email generation & anti-hallucination validator, Ollama fallback handling, PDFBox & POI resume parsing + file validation, DNS/MX domain verification & source-URL enforcement, seeded startup repository tests, and full end-to-end API + `TEST_EMAIL` safety guard integration tests.

### Frontend Tests & Production Build

```powershell
cd frontend
npm test
npm run build
```

---

## Deployment Notes (Free / Low-Cost Portable Setup)

- Activate `SPRING_PROFILES_ACTIVE=prod` and provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, and `TEST_EMAIL` via your hosting provider's environment settings (e.g., Neon/Supabase free PostgreSQL + Render/Fly.io container for `backend/Dockerfile`, and Vercel/Cloudflare Pages for `frontend/dist` with `VITE_API_BASE_URL` pointing to your backend `/api`).
- Ensure `SMTP_ENABLED=false` unless you deliberately configure an authenticated SMTP relay for your own `TEST_EMAIL`.

---

## Methodology & Known Limitations

- Full engineering, data-sourcing, verification, cost, and roadmap write-up: [`docs/METHODOLOGY.md`](docs/METHODOLOGY.md)
- **Known Limitations:**
  - Most direct personal founder emails are not publicly published (`Not publicly available`); MX lookup verifies domain mail routing, not individual inbox existence.
  - Scanned image-only PDFs without embedded text require manual entry (no OCR in MVP).
  - Sending is strictly sandboxed to `TEST_EMAIL` (no bulk or real founder sending).
  - Matching weights (`0.30 / 0.25 / 0.20 / 0.15 / 0.10`) are heuristic starting defaults.
