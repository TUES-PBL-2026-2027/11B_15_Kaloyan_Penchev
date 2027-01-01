# Implementation plan

We build horizontally: database, backend, frontend, then infrastructure. Only the current stage is planned in detail.

Statuses: not started, in progress, done.

| Stage | Result | Status |
|---|---|---|
| 1. Setup | The server starts and connects to the database | Done |
| 2. Database | All tables and indexes created by migrations | Not started |
| 3. Backend | Six working modules, tested through the API | Not started |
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

### 2.1 Database schema (not started)

**Goal:** all 12 tables with their constraints and indexes, as Flyway migrations.

- [ ] Auth: `users`, `user_profiles`, `auth_tokens`, `refresh_sessions`
- [ ] Company: `cities`, `companies`, `company_sectors`
- [ ] Personalization: `user_interests`, `company_follows`
- [ ] AI: `ai_conversations`, `ai_messages`
- [ ] Notification: `email_notifications`
- [ ] Test the constraints

**Done when:** Flyway creates everything in an empty database, and tests show that invalid data is rejected.

## Later stages

**3. Backend:** first a small GitHub Actions workflow that tests every pull request, then one module at a time: company, ingestion, auth, notification, personalization, AI. Endpoints are tried in Swagger UI and compared with the planned screens before a module is done.

**4. Frontend:** layout and API client, then the screens.

**5. Infrastructure:** client and server images, full Docker Compose, image publishing, Kubernetes.

## Open questions

| Question | Decide before |
|---|---|
| How is Wikidata data fetched, filtered and saved? | Ingestion module |
| How are sectors assigned? | Ingestion module |
| How do we keep the first import out of the weekly digest? | Personalization module |
| Which AI provider do we use? Gemini's terms require users to be 18 or older, and billing for apps offered in the EU. | AI module |
| Which routes do email verification and password reset use? | Frontend stage |
| Which gateway software do we use? | Infrastructure stage |
| Where is Scout hosted publicly? | After the platform is finished |
