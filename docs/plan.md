# Implementation plan

We build horizontally: database, backend, frontend, then infrastructure. Only the current stage is planned in detail.

Statuses: not started, in progress, done.

| Stage | Result | Status |
|---|---|---|
| 1. Setup | The server starts and connects to the database | Not started |
| 2. Database | All tables and indexes created by migrations | Not started |
| 3. Backend | Six working modules, tested through the API | Not started |
| 4. Frontend | The full application in the browser | Not started |
| 5. Infrastructure | A push to `main` updates the cluster | Not started |

## Stage 1: Setup

### 1.1 Project setup (not started)

**Goal:** a Spring Boot server that connects to PostgreSQL.

- [ ] Decide the Java and Spring Boot versions
- [ ] Decide the folder structure
- [ ] Decide how we run things during development
- [ ] Create the Spring Boot project
- [ ] Run PostgreSQL in Docker
- [ ] Connect the server and Flyway to the database

**Done when:** the server starts, connects to the database, and Flyway runs without errors.

### 1.2 Wikidata check (not started)

**Goal:** know what company data is available before we create the tables.

- [ ] Query European companies and see which fields are filled in
- [ ] Decide what counts as a startup
- [ ] Compare the results with the planned company tables

**Done when:** the startup rule and any table changes are recorded in `decisions.md`.

## Later stages

**2. Database:** Flyway migrations for the tables, constraints and indexes.

**3. Backend:** one module at a time: company, ingestion, auth, notification, personalization, AI. Endpoints are tried in Swagger UI and compared with the planned screens before a module is done.

**4. Frontend:** layout and API client, then the screens.

**5. Infrastructure:** client and server images, full Docker Compose, GitHub Actions, Kubernetes.

## Open questions

| Question | Decide before |
|---|---|
| How is Wikidata data fetched, filtered and saved? | Ingestion module |
| How are sectors assigned? | Ingestion module |
| How is a failed email retried if its content is not stored? | Database stage |
| How do we keep the first import out of the weekly digest? | Personalization module |
| Where are AI usage limits counted? | Database stage |
| Which routes do email verification and password reset use? | Frontend stage |
| Which gateway software do we use? | Infrastructure stage |
| Where is Scout hosted publicly? | After the platform is finished |
