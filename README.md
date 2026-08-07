# Hirewise — AI-Powered Applicant Tracking System

A full-stack ATS built with Spring Boot and a vanilla JS frontend, using free AI (via Groq)
for resume parsing and candidate-job match scoring.

## Screenshots

### Login

![Login](screenshots/login.png)

### Register

![Register](screenshots/register.png)

### Browse jobs

Candidates can search open jobs by keyword and location, and save jobs for later.

![Browse jobs](screenshots/browse%20jobs.png)

### Resume parsing by AI

Upload a PDF resume — AI extracts skills, experience, education, and writes a summary.

![Resume parsing by AI](screenshots/resume%20parsing%20by%20ai.png)

### My applications

Each application shows an AI match score, matched/missing skills, and pipeline status.

![My applications](screenshots/my%20applications.png)

### Saved jobs

![Saved jobs](screenshots/saved%20jobs.png)

### Post a new job (recruiter)

![New job posting by recruiter](screenshots/new%20job%20posting%20by%20recruiter.png)

### My job postings (recruiter)

![Job postings](screenshots/job%20postings.png)

### View applicants — ranked by AI match score

Recruiters can search/filter applicants by name, score, skill, and status.

![View applicants](screenshots/view%20applicants.png)

### Recruiter analytics

Pipeline breakdown, average match score, and per-job stats — rendered with Chart.js.

![Recruiter analytics](screenshots/recruiter%20analytics.png)

### Recruiter profile

![My profile](screenshots/my%20profile.png)

## Features

- JWT-based auth with two roles: `RECRUITER` and `CANDIDATE`
- Recruiters: create/edit/delete job postings, view applicants ranked by AI match score,
  move candidates through a pipeline (Applied → Screening → Interview → Offer → Rejected/Hired)
- Candidates: upload a PDF resume (auto-parsed by AI into skills/experience/education),
  browse open jobs, apply (AI scores the match instantly)
- AI integration via Groq (`llama-3.3-70b-versatile`, free, no credit card needed)
- **Skill gap analysis**: each application stores AI-identified matched vs. missing skills
- **AI candidate summaries**: a general profile summary (from resume parsing) and a
  per-application elevator-pitch summary (from match scoring)
- **Fault-tolerant AI scoring**: if the AI call fails, the application still saves with
  `matchScore: null` instead of being lost, plus a retry-score endpoint
- **Recruiter analytics**: job/application counts, pipeline breakdown, average match score,
  per-job applicant stats — rendered as real Chart.js charts
- **Email notifications**: candidates get an email when they apply and whenever a recruiter
  changes their application status. Best-effort — never blocks the underlying action
- **Password reset**: "Forgot password?" sends an 8-character reset code by email
- **Recruiter profile**: company name, website, phone, bio
- **Candidate profile editing**: update full name and phone
- **Job bookmarking**: candidates can save/unsave jobs for later
- **Resume view/download**: recruiters can view/download any applicant's resume PDF;
  candidates can view/download their own
- **Search & filter applicants**: by candidate name, minimum match score, skill, and status
- **Job search**: candidates can search open jobs by keyword and location
- **Pagination**: both the job board and the applicants list are paginated
- **Drag-and-drop resume upload** on the frontend

## Tech Stack

Java 17, Spring Boot 3.2, Spring Security + JWT, Spring Data JPA, PostgreSQL, Apache PDFBox,
Spring Mail, Chart.js, Lombok, Maven.

---

## 1. Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL running locally (or a remote instance)
- A free Groq API key

## Setup

`src/main/resources/application.properties` is gitignored since it holds real secrets
(DB password, API keys, email credentials). Copy the example file to get started:

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Then fill in your own values as described below.

## 2. Set up PostgreSQL

```sql
CREATE DATABASE ats_db;
```

Update `application.properties` if your credentials differ from the defaults:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/ats_db
spring.datasource.username=postgres
spring.datasource.password=postgres
```

Tables are auto-created on startup (`spring.jpa.hibernate.ddl-auto=update`).

## 3. Get a free Groq API key

1. Go to https://console.groq.com/keys
2. Sign in (Google/GitHub login works), click "Create API Key" — no credit card required
3. Paste it into `application.properties`:

```properties
groq.api.key=YOUR_KEY_HERE
```

## 4. Set up email notifications (optional)

Uses Gmail SMTP as a free example:

1. Enable 2-Step Verification: https://myaccount.google.com/security
2. Create an App Password: https://myaccount.google.com/apppasswords
3. Update `application.properties`:
```properties
spring.mail.username=your-email@gmail.com
spring.mail.password=your16characterapppassword
notifications.email.enabled=true
```

Don't want email right now? Set `notifications.email.enabled=false` — everything else still
works without it.

## 5. Run the backend

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080` (or whichever port you set in
`application.properties`).

## 6. Run the frontend

Open `frontend/index.html` directly in a browser — no build tools needed. If your backend
runs on a different port, update the `API_BASE` value near the top of the `<script>` block
in that file.

---

## API Overview

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `/login`, `/forgot-password`, `/reset-password` |
| Jobs | `GET /api/jobs` (search/paginate), `POST/PUT/DELETE /api/jobs`, `GET /api/jobs/mine` |
| Candidates | `GET/PUT /api/candidates/me`, `POST /api/candidates/me/resume`, `GET /api/candidates/{id}/resume` |
| Recruiters | `GET/PUT /api/recruiters/me` |
| Applications | `POST /api/applications/apply/{jobId}`, `GET /api/applications/mine`, `GET /api/applications/job/{jobId}` (search/filter/paginate), `PUT /api/applications/{id}/status`, `POST /api/applications/{id}/retry-score` |
| Saved jobs | `POST/DELETE /api/saved-jobs/{jobId}`, `GET /api/saved-jobs/mine` |
| Analytics | `GET /api/analytics/recruiter` |

## Project Structure

```
src/main/java/com/ats/
├── AtsApplication.java
├── config/          → SecurityConfig, GlobalExceptionHandler
├── security/        → JWT filter/util, UserDetails, CurrentUserProvider
├── entity/          → User, Candidate, Job, JobApplication, RecruiterProfile,
│                       SavedJob, PasswordResetToken, enums
├── repository/       → Spring Data JPA repositories
├── service/          → AIService (Groq), ResumeParsingService, MatchingService,
│                        AuthService, CandidateService, JobService, ApplicationService,
│                        NotificationService, PasswordResetService, RecruiterService,
│                        SavedJobService, AnalyticsService
├── controller/       → AuthController, JobController, CandidateController,
│                        ApplicationController, RecruiterController, SavedJobController,
│                        AnalyticsController
└── dto/              → AuthDtos, PasswordResetDtos, PageResponse
```

## Suggested Next Steps

- AI interview question generation based on a candidate's resume
- AI feedback on resume quality
- Job recommendations for candidates
- Export candidate profiles as PDF
- Docker support
- Swagger/OpenAPI documentation
- Unit and integration tests
