# FounderReach — Product, Data & Engineering Methodology

---

## 1. Approach

### Problem Statement
Students, early-career engineers, and job seekers in India often struggle to break into high-growth startups through generic job portals. While cold-emailing startup founders directly is an effective channel, candidates face four friction points:

1. **Discovery noise:** Mainstream directories mix unverified companies, stale listings, and poorly tagged industries.
2. **Lack of relevance clarity:** Candidates cannot easily tell *why* a startup aligns with their specific coursework, projects, or internships.
3. **Contact uncertainty:** Guessing personal founder emails leads to high bounce rates and wasted effort, while many platforms blur the line between verified public contacts and unverified guesses.
4. **Generic AI outreach:** Paid LLM wrappers frequently invent shared backgrounds, exaggerate product details, and produce robotic templates that founders ignore.

### Translation into Product Modules
FounderReach translates these challenges into an end-to-end workflow built as a single modular monolith:

- **Module A (Profile & Resume Extraction):** Candidates upload a PDF or DOCX resume or enter background details manually. Deterministic extraction populates structured fields for explicit user review before saving—never inventing missing credentials.
- **Module B (Verified Indian Startup Database):** An independently seeded PostgreSQL catalog of 34 genuine Indian startups with founder metadata, clickable source provenance, and an extensible CSV import pipeline.
- **Module C (Explainable Discovery & Ranking):** Multi-filter search paired with a configurable weighted matching engine (0–100) that explains *why* each startup fits in plain English.
- **Module D (Company & Founder Profiles):** Dedicated pages separating verified facts (`Not publicly available` where absent) from algorithmic match scores.
- **Module E (Grounded Cold-Email Generation):** A provider-agnostic `EmailGenerationService` interface supporting a zero-dependency deterministic engine (`RuleBasedEmailGenerationService`), optional local LLM (`OllamaEmailGenerationService`), and a post-generation `EmailGroundingValidator`.
- **Module F (Founder Email Discovery & Verification):** Explicit verification tiers (`PUBLICLY_PUBLISHED`, `MX_VALID`, `DOMAIN_VALID`, `INFERRED_UNVERIFIED`, `UNKNOWN`), live DNS/MX lookups via Java JNDI, and a manual correction workflow with mandatory provenance rules.
- **Module G (Safe Email Review & Test Sending):** A polished split-pane Email Studio with word-count indicators and a hard backend safety guard restricting outgoing mail strictly to `TEST_EMAIL` (with transparent simulated fallback when SMTP is disabled).
- **Module H (Outreach Tracker & Analytics):** Pipeline tracking across `DRAFT`, `READY`, `TEST_SENT`, `FOLLOW_UP`, `REPLIED`, and `CLOSED`, duplicate outreach prevention per founder, and honest analytics clearly distinguishing simulated/manual entries from live delivery.

---

## 2. Data sourcing

### Dataset Construction Philosophy
Accuracy and traceability were prioritized over inflated row counts. Rather than generating synthetic startups or scraping behind authentication walls, the seed dataset (`data/indian_startups_seed.csv`) was manually researched and cross-checked across 34 real Indian startups spanning Bengaluru, Chennai, Hyderabad, Mumbai, and Surat.

### Discovery Sources & Provenance
All records were verified on `2026-12-06` using public web search against:
- Official company websites and official `/careers` or `/contact` pages (e.g., `https://www.sarvam.ai`, `https://signoz.io`, `https://tooljet.com`, `https://www.appsmith.com`, `https://www.suprsend.com`, `https://www.composio.dev`, `https://smallest.ai`, `https://www.rocketlane.com`, `https://agnikul.in`, `https://pixxel.space`, `https://www.exponent.energy`, `https://www.orangehealth.in`, `https://setu.co`, `https://zerodha.com`).
- Public Y Combinator company directory and job board listings (e.g., `https://www.ycombinator.com/companies`, `https://www.workatastartup.com`, `https://www.ycombinator.com/companies/clueso`).
- Public company LinkedIn pages and official ATS portals (e.g., `https://www.linkedin.com/company/signoz/`, `https://www.linkedin.com/company/appsmith/`, `https://app.ashbyhq.com/composio`, `https://skyroot.zohorecruit.in/recruit/ViewJobs.l`).
- Public Indian startup funding and ecosystem coverage used solely to confirm stage, headcount range, or founder roles where publicly reported.

### Anti-Fabrication Standards
- Every `Startup` links to one or more `StartupSource` records (`source_name`, `source_url`, `source_type`, `verified_at`).
- Fields that could not be verified publicly (such as exact team size for smaller firms, unlisted funding rounds, missing careers pages, or unverified LinkedIn founder slugs) are stored as `NULL` in PostgreSQL and explicitly rendered in the API and UI as **`Not publicly available`**.
- No personal founder email addresses were guessed or fabricated in the seed data. Where official websites publish company-wide hiring or contact addresses (such as `humancapital@agnikul.in`, `join@pixxel.space`, `contact@exponent.energy`, `jobs@orangehealth.in`, `hello@tooljet.com`, `careers@sarvam.ai`), those are stored explicitly with `EmailContactType.COMPANY_PUBLIC` and `VerificationStatus.PUBLICLY_PUBLISHED`.

### Ongoing Expansion
The platform includes an authenticated CSV import endpoint (`POST /api/startups/import-csv`) and UI modal (`CsvImportModal`) using Apache Commons CSV so operators can safely ingest additional verified startups without database downtime.

---

## 3. Email-finding method

### Discovery Workflow
FounderReach models contact discovery around progressive verification rather than guessing:

1. **Official Website & Careers Pages (`OFFICIAL_CONTACT_PAGE`):** Inspect official `/contact`, `/about`, and `/careers` pages for publicly published addresses.
2. **Public Founder Profiles (`FOUNDER_PUBLIC_PROFILE`):** Capture public links (such as LinkedIn or YC profiles) and any explicitly shared contact addresses.
3. **Press Releases & Accelerator Directories (`PRESS_RELEASE`, `ACCELERATOR_PROFILE`):** Record verified contact channels disclosed in public announcements.
4. **Domain DNS/MX Verification (`DOMAIN_MX_CHECK`):** Run live DNS `A` and `MX` record lookups via Java's JNDI DNS provider (`DnsMxLookupService`) against the startup's official domain (`signoz.io`, `sarvam.ai`, etc.).
5. **Manual Correction & Provenance Entry (`MANUAL_ENTRY`):** Allow users to add or correct founder email records with source attribution.

### Verification Taxonomy & Guardrails
Each email record carries an explicit `VerificationStatus`:

| Status | Meaning | Confidence | Guardrail |
| :--- | :--- | :--- | :--- |
| `PUBLICLY_PUBLISHED` | Observed on an official public source URL | `HIGH` | Automatically downgraded to `INFERRED_UNVERIFIED` by backend if no `sourceUrl` is supplied |
| `MX_VALID` | Domain publishes valid DNS MX mail exchanger records | `MEDIUM` | UI explicitly warns MX proves domain mail routing, **not** that a personal mailbox exists |
| `DOMAIN_VALID` | Domain resolves DNS `A` records, no verified MX | `LOW` | Treated as domain existence only |
| `INFERRED_UNVERIFIED` | Candidate pattern (`first@domain`) or unsourced manual entry | `UNVERIFIED` | Never persisted automatically as verified; displayed strictly as unverified candidate |
| `UNKNOWN` | No email discovered | `UNVERIFIED` | Displayed as `Not publicly available` |

Intrusive mailbox probing (`SMTP VRFY` or `RCPT TO` handshakes) and scraping behind login walls are deliberately avoided to respect provider terms of service and prevent domain/IP blacklisting.

### Measuring Accuracy
In production operation, email accuracy can be measured across three metrics:
1. **Hard-Bounce Rate by Tier:** Comparing delivery bounce rate across `PUBLICLY_PUBLISHED` vs `MX_VALID` vs `INFERRED_UNVERIFIED` cohorts (only once real user outreach is enabled with user-owned SMTP/OAuth).
2. **Source Audit Precision:** Periodic random sampling (e.g. 50 records/month) comparing stored contacts against live official websites.
3. **Freshness Decay:** Tracking days elapsed since `last_checked_at` and flagging records older than 90 days for re-verification.

### Estimated Cost per 1,000 Founders (Assumptions & Planning Estimates)
*(Note: The figures below are transparent planning estimates based on public architectural patterns rather than vendor invoices or benchmark tests executed during this MVP.)*

- **Free / Zero-Software-Cost Path (Currently Implemented):**
  - Official page curation + DNS/MX lookups via JNDI + manual entry: **$0 software cost** (bounded only by human curation time, roughly 3–5 minutes per startup, or ~50–80 hours for 1,000 startups if done manually without automation).
- **Semi-Automated / Scale-Up Path (Proposed Future):**
  - Crawling official company websites (`robots.txt`-compliant HTTP fetches on `/about`, `/team`, `/contact`): **~$1–$5** in minimal compute/bandwidth per 1,000 domains.
  - Optional third-party B2B enrichment/verification APIs (only if adopted at scale for pattern verification where permissible): typically ranges around **$15–$50 per 1,000 verified lookups** depending on provider tier and batch volume.

---

## 4. Matching and personalisation

### Explainable Weighted Matching Engine
`MatchingEngineService` computes a normalized **0–100 Overall Match Score** using configurable weights stored in `application.yml` (`MatchingProperties`):

$$\text{Overall Score} = 0.30 \times \text{Skill} + 0.25 \times \text{Industry} + 0.20 \times \text{Career Interest} + 0.15 \times \text{Experience/Project} + 0.10 \times \text{Location}$$

*(These weights are initial heuristic design choices—not empirically calibrated against hiring or reply conversion data.)*

Each dimension is calculated deterministically:
1. **Skill Match (30%):** Matches user's saved skills and project `techStack` tokens against curated domain skill maps (`INDUSTRY_TECH_SIGNALS`) plus normalized tokens from the startup's verified industry and description.
2. **Industry Match (25%):** Evaluates direct and token overlap between user `preferredIndustries` and `startup.industry` / `startup.description`.
3. **Career Interest Match (20%):** Grants a full 100 signal when the startup appears in `user.targetCompanies`, or scores keyword alignment between `user.careerGoals`/`headline` and company focus.
4. **Experience & Project Relevance (15%):** Checks overlap between user `experiences` (`roleTitle`, `description`) and `projects` against startup technology/domain context.
5. **Location Match (10%):** Normalizes Indian city variants (`Bangalore` $\leftrightarrow$ `Bengaluru`, `Gurgaon` $\leftrightarrow$ `Gurugram`) and checks `Remote` or user current city alignment.

Every score is accompanied by a human-readable `explanation` string (e.g., *"Strong match (88/100) because you have relevant skills (Java, Spring Boot, Docker), and the company operates in your preferred domain..."*) and an explicit `factualBasisNotice` clarifying that the score is algorithmic rather than an external endorsement.

### Grounded Cold-Email Personalisation & Anti-Hallucination Design
Cold-email generation sits behind the `EmailGenerationService` interface with two implementations:

1. **`RuleBasedEmailGenerationService` (Default, Always Available):** Assembles concise 80–150 word emails strictly from verified profile fields (skills, top experience/project, or education fallback) and verified company/founder metadata, tailored by `OutreachPurpose` (`INTERNSHIP`, `FULL_TIME_ROLE`, `PRODUCT_CHAT`, `EXPLORING_OPPORTUNITIES`).
2. **`OllamaEmailGenerationService` (Optional Local LLM):** When `OLLAMA_ENABLED=true` and `http://localhost:11434/api/tags` responds, sends **only** structured verified fields with explicit negative constraints (`NEVER invent shared colleges, past colleagues, metrics...`) to the local model. Any timeout, HTTP failure, or parse error automatically falls back to `RuleBasedEmailGenerationService`.

Every generated draft passes through **`EmailGroundingValidator`**, which:
- Strips generic AI clichés (`"I hope this email finds you well"`, `"game-changer"`, `"synergy"`, `"delve into"`).
- Flags unverified shared-background assertions (`"fellow alumnus"`, `"we both attended"`, `"we both worked at"`).
- Verifies target startup presence and checks safe word-count boundaries (targeting 80–150 words).
- If an Ollama-generated draft fails validation, `EmailOrchestrationService` automatically discards it and substitutes the verified deterministic output.
- Persists `personalizationSignals` and `generationInputsSnapshot` on `email_drafts` for auditability.

---

## 5. Tools and AI used

### Implemented Runtime AI & Parsing Tools
- **Deterministic NLP / Rule-Based Email Engine (`RuleBasedEmailGenerationService`):** Runs completely locally in Java with zero external API keys or model downloads.
- **Optional Local LLM Adapter (`OllamaEmailGenerationService`):** Connects via Spring `RestClient` to a user-hosted Ollama instance (`llama3.2:3b` default). *(Note: Ollama was not installed on the local development machine during verification, so live Ollama inference was not exercised; the fallback path when Ollama fails/is unreachable was verified via mocked unit tests in `EmailOrchestrationFallbackTest`.)*
- **Apache PDFBox (`3.0.4`) & Apache POI (`5.4.0`):** In-memory PDF and DOCX text extraction combined with regex and curated skill/city dictionaries—zero paid document-AI APIs required.
- **Java JNDI DNS Client (`com.sun.jndi.dns.DnsContextFactory`):** Free native DNS `A` and `MX` lookup without external verification APIs.

### Development & Research Tooling
- **Google Antigravity (AI Engineering Assistant):** Used to accelerate backend, frontend, test, and documentation authoring under senior-engineer review.
- **Web Search (`search_web`):** Used interactively during dataset construction to verify real Indian startups, official websites, careers links, founder names, roles, and publicly disclosed contact addresses.

---

## 6. Tech stack and architecture

```
React 19 + TypeScript + Vite + Tailwind CSS + Recharts
                      │  (Axios + JWT Bearer)
                      ▼
       Spring Boot 3.5.7 Modular Monolith (Java 21)
  ┌────────────┬───────────────┬──────────────┬────────────┐
  │ Auth & JWT │ Resume Parser │ Matching     │ Email AI & │
  │ Profile    │ (PDFBox/POI)  │ Engine       │ Safety     │
  └────────────┴───────────────┴──────────────┴────────────┘
                      │  (Spring Data JPA + Flyway)
                      ▼
             PostgreSQL 16/18 Database
```

### Architecture Decisions
- **Modular Monolith vs Microservices:** A single Spring Boot 3.5.7 deployment avoids premature distributed complexity (no Kafka, Redis, or service meshes) while keeping clean package separation (`resume`, `discovery`, `matching`, `email`, `outreach`, `security`).
- **PostgreSQL + Flyway:** Enforces normalized schema integrity (`V1__init_schema.sql`) with unique constraints preventing duplicate skills, duplicate founder emails, and duplicate user-founder outreach records.
- **Spring Security + Stateless JWT:** Protects all user profile, email draft, and outreach records per authenticated `user_id`.
- **Portable Configuration & Docker Compose:** Externalized `.env` configuration with `dev` and `prod` profiles, `/api/health`, `/swagger-ui.html`, multi-stage backend Dockerfile, and Nginx-proxied frontend Dockerfile.

---

## 7. Costs

### Current MVP Running Cost: **$0 / month**
- **AI & Resume Parsing:** $0 (Rule-based Java engine + PDFBox + Apache POI; optional Ollama runs locally on user hardware).
- **Email Verification:** $0 (Native Java JNDI DNS/MX queries).
- **Email Sending:** $0 (Test-only `TEST_EMAIL` mode defaults to `SIMULATED_NO_SMTP`, or uses the user's existing SMTP credentials).
- **Local Runtime:** $0 via Docker Compose or local PostgreSQL + JVM + Vite.

### Low-Cost Deployment & Scale-Up Estimates
*(Planning estimates for hosting the MVP externally vs scaling to real users):*

- **Free / Hobby Deployment Tier (~$0–$5/month):**
  - Static Frontend: Cloudflare Pages / Vercel / Netlify free tier ($0).
  - Managed PostgreSQL: Neon or Supabase free tier ($0, up to ~500 MB storage, plenty for thousands of startup records and early users).
  - Backend JVM Container: Render / Koyeb / Fly.io free or starter VM ($0–$7/month; note cold-start behavior on free tiers).
- **Early Production Scale (~1,000 Monthly Active Users / 10,000 emails via user-connected or transactional mail):**
  - Managed PostgreSQL + 2 vCPU Backend Container: ~$20–$40/month.
  - Transactional Email (if platform-sent rather than Gmail OAuth/copy-paste, e.g., Amazon SES / Postmark / Resend): roughly ~$1–$15/month at low volume.
  - Optional Local/Self-Hosted Small LLM GPU/CPU inference or free-tier APIs if upgraded later: ~$10–$30/month depending on concurrency.

---

## 8. Limitations and trade-offs

1. **Public Founder Emails Are Often Unavailable:** Most startup founders do not publish personal email addresses openly. FounderReach explicitly shows `Not publicly available` (or official company `careers@`/`support@` addresses where verified) rather than pretending guessed patterns are deliverable.
2. **No OCR for Image-Only PDFs:** `ResumeParserService` extracts selectable text via PDFBox/POI. Scanned image-only resumes return an explicit `FAILED` notice instructing the user to enter details manually.
3. **Lexical/Curated Skill Matching vs Embeddings:** Using token matching and curated `INDUSTRY_TECH_SIGNALS` maps guarantees deterministic, explainable scores at $0 cost, but can miss nuanced semantic overlap compared to vector embeddings.
4. **Heuristic Matching Weights:** The `0.30 / 0.25 / 0.20 / 0.15 / 0.10` weights are initial product assumptions and have not been tuned against live reply data.
5. **Test-Only Sending Safety Gate:** Outgoing mail is deliberately restricted to `TEST_EMAIL` (defaulting to simulated mode when SMTP is disabled); bulk sending and live founder outreach are disabled by design for this assignment.
6. **Point-in-Time Dataset Freshness:** Startup stage, hiring status, and founder roles reflect public records checked on `2026-12-06` and require periodic CSV updates or automated refresh pipelines over time.

---

## 9. Beyond the product

To differentiate FounderReach beyond Mapped and generic cold-email directories, future iterations should prioritize features that improve **response probability** and **trust**, rather than increasing email volume:

### Implemented in Current MVP vs Proposed Future Enhancements

| Capability | Current MVP Status | Proposed Next Iteration |
| :--- | :--- | :--- |
| Verified Indian startup catalog + provenance | **Implemented** (34 startups + CSV import) | Automated `robots.txt`-compliant weekly freshness checker & source reliability score |
| Explainable weighted matching | **Implemented** (5 dimensions, 0–100) | Job-description-to-founder matching + semantic embeddings via local `nomic-embed-text` |
| Grounded cold-email drafting | **Implemented** (Rule-based + optional Ollama + validator) | Email specificity & readability scorer + founder-interview/blog citation grounding |
| DNS/MX verification & manual correction | **Implemented** (JNDI MX + strict verification badges) | User-owned Gmail/Outlook OAuth draft creation (send from candidate's own inbox) |
| Duplicate outreach prevention & tracker | **Implemented** (DB constraint + 6 statuses + analytics) | Smart follow-up timing recommendations & reply-rate calibration of matching weights |

### Highest-Value Future Differentiators
1. **Job-Description-to-Founder Matching:** Allowing candidates to paste an open role URL from a startup's careers page, map required skills automatically to their resume, and draft a targeted note directly to the relevant engineering founder or hiring manager.
2. **Verified Hiring-Signal & Change Monitoring:** Tracking public careers-page updates, seed/Series A announcements, or open-source repo releases so students reach out right when a team is actively expanding.
3. **Candidate-Owned Gmail Draft Integration:** Creating personalized drafts directly in the user's own Gmail account (using OAuth `gmail.compose`) preserves authentic sender reputation and ensures the candidate reviews every word before hitting Send—eliminating spammy automated blasts.
4. **Email Quality & Specificity Scoring:** Scoring drafts before sending on concreteness (referencing a real project/API rather than adjectives), brevity (<140 words), and single-ask clarity.
