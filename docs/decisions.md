# Decisions

## 1. Horizontal implementation

We build by layers: database, backend, frontend, then infrastructure. This lets us focus on one technology at a time.

## 2. GitHub Flow

Each part is built on a short-lived branch and merged into `main` through a pull request. It is simple and keeps `main` working.

## 3. Merge commits

We do not squash branches when merging, so the history shows how each part was built.

## 4. Conventional Commits

Messages follow `type(scope): description`, which makes the history easy to read.

## 5. Java 25, Spring Boot 4.2 and PostgreSQL 18

Java 25 has long-term support, Spring Boot 4.2 is the current stable version, and PostgreSQL 18 matches the storage path in the architecture document.

## 6. One repository

The frontend, backend and infrastructure live in separate folders of the same repository, so one pull request can change them together.

## 7. Only the database runs in Docker during development

The server runs directly on the computer, which makes restarts and debugging faster. Scout's database uses port 5433 to avoid clashing with other PostgreSQL containers.

## 8. What counts as a startup

Wikidata has no useful "startup" label, so Scout includes a company if it:

- was founded in 2015 or later and has not closed
- is based in Europe, not counting Russia, Turkey and Kazakhstan
- has a company type such as business, enterprise, software company or startup, and is not a school, nonprofit or similar
- has a website and a name
- has no parent company

On 2027-01-01 this matched about 6,550 companies.

## 9. Email content is not stored

Verification and reset emails are tried a few times right away; if they still fail, the user asks for a new code. The weekly digest is built again from the company data. This keeps codes out of the database.

## 10. AI usage is counted in memory

The counts reset when the server restarts, which only gives a few extra questions. It is simple and needs no table.
