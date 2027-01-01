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

## 11. Most checks live in Java

Java checks the form of the data, the fixed lists (as enums) and the business rules. The database guarantees required columns, unique values and links between tables. The frontend checks only for convenience.

## 12. Countries and sectors

Scout covers 45 European countries: the 27 EU members, the United Kingdom, Switzerland, Norway, Iceland, Liechtenstein, Albania, Andorra, Belarus, Bosnia and Herzegovina, Georgia, Kosovo, Moldova, Monaco, Montenegro, North Macedonia, San Marino, Serbia and Ukraine. The import, filters and interests all use the same lists. The sector "Other" cannot be chosen as an interest, because it says nothing about a company.

## 13. Imports never delete companies

Deleting a company would also delete everyone's follows. Companies that should not appear are hidden instead.

## 14. The AI is read-only

It can search and explain, but not change data. Companies in its answers have a follow button, so the user decides.

## 15. Chat history

The AI module has two tables, `ai_conversations` and `ai_messages`. Only signed-in users' chats are saved, and users can delete them.

## 16. Modules are used only through `api/`

Each `api` package, and `api/event` if there is one, is marked with `@NamedInterface` in its `package-info.java`. Everything else goes into `internal/`. Tests fail if a module breaks this.

## 17. How the company feed works

The feed returns pages of 20 companies, 100 at most, with the newest founded first. Search finds any part of a name. Users can pick several sectors and countries, and one city: values of the same filter mean "or", different filters mean "and".

## 18. Module interfaces grow when needed

A module's `api` package gets a method only when another module needs it, so we do not guess.

## 19. Tests use their own schema

Tests run in the `test` schema of the same database, so they never touch the local data.

## 20. Companies come from QLever

Wikidata's official query service is too slow for all of Europe. QLever, a copy of Wikidata run by a university, answers in seconds. If it is down one week, Scout keeps the data it has.

## 21. How the import runs

It runs every Monday at 03:00, and at startup when there are no companies. Everything is saved together or not at all. Nothing is saved if fewer than 5,000 companies are found, because the download is then probably incomplete. Companies with unusable required values are skipped.

## 22. Sectors are found by words

Each sector has a list of words. They are searched in the company's industries, and in its description only if the industries match nothing. A company can have several sectors, and gets "Other" when nothing matches. On 2027-01-01 that was 18% of companies, mostly because Wikidata says nothing about what they do.
