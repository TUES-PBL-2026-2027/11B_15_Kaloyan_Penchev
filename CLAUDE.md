# Scout

A platform for discovering European startups: React frontend, Spring Boot modular monolith, PostgreSQL.

- `docs/architecture.pdf`: what Scout is. The starting point, open to discussion.
- `docs/plan.md`: what we build and where we are. Read it at the start of a session.
- `docs/decisions.md`: what we decided, each with a short explanation.

## How we work

The goal is for Kaloyan to understand everything that is built. For each part of the plan:

1. Discuss the important decisions and options, with a recommendation. Kaloyan decides.
2. Agree on the scope, then build only that.
3. Walk through the code and explain new concepts.
4. Run it and test it together.
5. Kaloyan reviews the commits before the pull request.

Rules:

- Parts are meaningful pieces of work: neither a whole stage nor tiny steps.
- No code before the approach is agreed.
- No unapproved features or libraries.
- Prefer the simplest solution that works.
- No comments in code. Clear names explain it, and important reasons go in `docs/decisions.md`.
- Say so when something is uncertain or seems like a bad idea.
- Do not move on while something is broken or unclear.

## Git

- GitHub Flow: one short-lived branch per part, such as `feat/company-module`, merged through a pull request with a merge commit.
- Conventional Commits: `type(scope): description`, such as `feat(company): add search by name`. Types: `feat`, `fix`, `test`, `docs`, `refactor`, `chore`.
- One logical change per commit, and the project still builds.
- Claude commits on feature branches without waiting for approval. Pushing, opening pull requests and merging need Kaloyan's approval.
- Keep the default Claude attribution in commits and pull requests.
- Tests pass before merging.
- Never commit passwords, API keys or `.env`.
- Never edit a merged Flyway migration; add a new one.

## Structure and names

Each module in `server/src/main/java/com/scout/` has these folders, created only when needed:

- `api/`: what other modules can call, such as `CompanyApi`
- `event/`: what the module announces, named after what happened, such as `CodeCreated`
- `internal/`: everything else, in `controller/`, `dto/request/`, `dto/response/`, `service/`, `repository/`, `entity/`, or a folder for a special job such as `security/`

Rules:

- Folder names are singular.
- Names end with their role: `...Controller`, `...Service`, `...Repository`, `...Request`, `...Response`. Entities are named after the thing itself, such as `Company`. Helper classes say what they do, such as `SectorClassifier`.
- Tests are named after the class they test, plus `Tests`, and sit in the same package. Tests of the whole server say what they check, such as `ModularityTests`.

## Documentation

- Update the plan in the same branch as the work it describes.
- Record important decisions in `docs/decisions.md`.
- Do not repeat the architecture document or describe code that explains itself.

## Commands

First time only: copy `.env.example` to `.env` and set a password, using only letters, digits, `-` and `_`, without quotes. Set `JWT_SECRET` to the output of `openssl rand -hex 32`.

- Start the database and Mailpit: `docker compose up -d --wait` (from the repo root)
- Stop them: `docker compose down` (add `-v` only to delete all its data)
- Run the server: `./gradlew bootRun` (from `server/`)
- Companies: the server imports them from Wikidata by itself when it starts with none, which takes about 10 seconds
- Try the API: open http://localhost:8080/swagger-ui.html while the server runs
- Read the emails Scout sends: open http://localhost:8025 (Mailpit catches them, nothing reaches a real address)
- Build and test the server: `./gradlew build` (from `server/`, needs the database running)
