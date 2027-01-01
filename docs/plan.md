# Implementation plan

We build horizontally: database, backend, frontend, then infrastructure. Only the current stage is planned in detail.

Statuses: not started, in progress, done.

| Stage | Result | Status |
|---|---|---|
| 1. Setup | The server starts and connects to the database | Done |
| 2. Database | All tables and indexes created by migrations | Done |
| 3. Backend | Six working modules, tested through the API | In progress |
| 4. Frontend | The full application in the browser | Not started |
| 5. Infrastructure | A push to `main` updates the cluster | Not started |

## Stage 1: Setup

### 1.1 Project setup (done)

**Goal:** a Spring Boot server that connects to PostgreSQL.

- [x] Decide the Java and Spring Boot versions
- [x] Decide the folder structure
- [x] Decide how we run things during development
- [x] Create the Spring Boot project
- [x] Run PostgreSQL in Docker
- [x] Connect the server and Flyway to the database

**Done when:** the server starts, connects to the database, and Flyway runs without errors.

### 1.2 Wikidata check (done)

**Goal:** know what company data is available before we create the tables.

- [x] Query European companies and see which fields are filled in
- [x] Decide what counts as a startup
- [x] Compare the results with the planned company tables

**Done when:** the startup rule and any table changes are recorded in `decisions.md`.

**Result:** the planned company tables need no changes. Of the companies that match the rule:

- about 83% have a city, so the rest appear only in the feed
- about a third have no industry, which makes assigning sectors harder
- fewer than 10% have a logo, so the frontend needs a fallback

The official Wikidata query service timed out on Europe-wide queries. QLever, a public copy, answered them in seconds but limits how much we can query per minute.

## Stage 2: Database

### 2.1 Database schema (done)

**Goal:** all 12 tables with their constraints and indexes, as Flyway migrations.

- [x] Auth: `users`, `user_profiles`, `auth_tokens`, `refresh_sessions`
- [x] Company: `cities`, `companies`, `company_sectors`
- [x] Personalization: `user_interests`, `company_follows`
- [x] AI: `ai_conversations`, `ai_messages`
- [x] Notification: `email_notifications`
- [x] Test the constraints

**Done when:** Flyway creates everything in an empty database, and tests show that invalid data is rejected.

## Stage 3: Backend

Each module is one part, built in the same order: entities and repositories, services, endpoints, tests. A module is done when:

- its endpoints work in Swagger UI and its tests pass
- other modules use only its `api/` and `event/` packages
- its endpoints cover the screens that need them

The endpoints below are a first version and may change when we discuss each module.

### 3.1 Backend foundation (done)

**Goal:** what every module needs, before the first one.

- [x] GitHub Actions runs the tests on every pull request
- [x] Spring Modulith test that checks the module boundaries
- [x] Swagger UI
- [x] One common format for API errors

### 3.2 Company module (done)

**Goal:** browse companies through the API.

- [x] Lists of sectors and countries
- [x] Feed with pages, search by name, and filters by sector, country and city
- [x] Company page
- [x] Cities with their number of companies, for the globe
- [x] Invalid page numbers and sizes return 400

Endpoints: `GET /api/companies`, `GET /api/companies/{id}`, `GET /api/cities`, `GET /api/sectors`, `GET /api/countries`

### 3.3 Ingestion module (done)

**Goal:** fill the database with real companies and refresh them every week.

- [x] Fetch companies and cities from Wikidata
- [x] Apply the startup rule and check the values
- [x] Assign sectors
- [x] Save through a new `CompanyApi`, skipping locked companies
- [x] Run weekly, and at startup when there are no companies

No endpoints.

### 3.4 Auth module (done)

**Goal:** accounts, sessions and profiles.

- [x] Registration and email verification
- [x] Sign in, sign out and session refresh
- [x] Account lock after too many wrong passwords
- [x] Password reset
- [x] Profile and digest setting
- [x] Account deletion
- [x] Failed sign-ins return 401 and forbidden actions 403, in the common error format

Endpoints: `POST /api/auth/...` (`register`, `verify`, `resend-code`, `login`, `refresh`, `logout`, `forgot-password`, `reset-password`), `GET`, `PATCH` and `DELETE /api/profile`

### 3.5 Notification module (done)

**Goal:** send verification and password reset emails.

- [x] Listen to events from the auth module
- [x] Send the emails and retry failures
- [x] Record each email without its text
- [x] Delete these records after 30 days, or when the account is deleted

No endpoints.

### 3.6 Personalization module (not started)

**Goal:** adapt Scout to each user.

- [ ] Interests
- [ ] Follow and unfollow
- [ ] Recommendations
- [ ] Weekly digest, sent by the notification module after the import publishes an event

Endpoints: `GET` and `PUT /api/interests`, `GET /api/follows`, `PUT` and `DELETE /api/follows/{companyId}`, `GET /api/recommendations`

### 3.7 AI module (not started)

**Goal:** answer questions using Scout's data.

- [ ] Read-only functions for the assistant
- [ ] Answers, personalized for signed-in users
- [ ] Chat history
- [ ] Usage limits for visitors and users

Endpoints: `POST /api/assistant/messages`, `GET /api/assistant/conversations`, `GET` and `DELETE /api/assistant/conversations/{id}`

## Later stages

**4. Frontend:** layout and API client, then the screens.

**5. Infrastructure:** client and server images, full Docker Compose, sending emails through Gmail over an encrypted connection, a shutdown that does not wait long for unsent emails, a gateway that limits request size and how often one address can call `/api/auth`, image publishing, Kubernetes.

## Open questions

| Question | Decide before |
|---|---|
| How do we keep the first import out of the weekly digest? | Personalization module |
| Which AI provider do we use? Gemini's terms require users to be 18 or older, and billing for apps offered in the EU. | AI module |
| Which routes do email verification and password reset use? | Frontend stage |
| Which gateway software do we use? | Infrastructure stage |
| Where is Scout hosted publicly? | After the platform is finished |
