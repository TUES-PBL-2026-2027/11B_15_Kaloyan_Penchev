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

## 7. Only the database and Mailpit run in Docker during development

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

Verification and reset emails are tried a few times right away; if they still fail, the user asks for a new code. A weekly digest that still fails is skipped. This keeps codes out of the database.

## 10. AI usage is counted in memory

The counts reset when the server restarts, which only gives a few extra questions. It is simple and needs no table.

## 11. Most checks live in Java

Java checks the form of the data, the fixed lists (as enums) and the business rules. The database guarantees required columns, unique values and links between tables. The frontend checks only for convenience.

## 12. Countries and sectors

Scout covers 45 European countries: the 27 EU members, the United Kingdom, Switzerland, Norway, Iceland, Liechtenstein, Albania, Andorra, Belarus, Bosnia and Herzegovina, Georgia, Kosovo, Moldova, Monaco, Montenegro, North Macedonia, San Marino, Serbia and Ukraine. The import and the filters use the same lists.

## 13. Imports never delete companies

Deleting a company would also delete everyone's follows. Companies that should not appear are hidden instead.

## 14. The AI is read-only

It can search and explain, but not change data. Companies in its answers have a follow button, so the user decides.

## 15. Chat history

The AI module has two tables, `ai_conversations` and `ai_messages`. Only signed-in users' chats are saved, and users can delete them.

## 16. Modules are used only through `api/` and `event/`

`api/` holds what other modules can call, and `event/` what the module announces. Both are marked with `@NamedInterface` in their `package-info.java`. Everything else goes into `internal/`. Tests fail if a module breaks this.

## 17. How the company feed works

The feed returns pages of 20 companies, 100 at most, with the newest founded first. Search finds any part of a name. Users can pick several sectors and countries, and one city: values of the same filter mean "or", different filters mean "and".

## 18. Module interfaces grow when needed

A module's `api` package gets a method only when another module needs it, so we do not guess.

## 19. Tests use their own schema

Tests run in the `test` schema of the same database, so they never touch the local data.

## 20. Companies come from QLever

Wikidata's official query service is too slow for all of Europe. QLever, a copy of Wikidata run by a university, answers in seconds. If it is down one week, Scout keeps the data it has.

## 21. How the import runs

It runs every Monday at 07:00, so the weekly digest arrives in the morning, and at startup when there are no companies. Everything is saved together or not at all. Nothing is saved if fewer than 5,000 companies are found, because the download is then probably incomplete. Companies with unusable required values are skipped.

## 22. Sectors are found by words

Each sector has a list of words. They are searched in the company's industries, and in its description only if the industries match nothing. A company can have several sectors, and gets "Other" when nothing matches. On 2027-01-01 that was 18% of companies, mostly because Wikidata says nothing about what they do.

## 23. Signing in uses two tokens

The access token is a signed JWT that lasts 15 minutes and is sent with each request. The refresh token lasts 30 days in a cookie that page scripts cannot read, and only its hash is stored, so a session can be cancelled. The refresh token is not replaced on each use, because that causes problems with several open tabs.

## 24. Codes instead of links

Email verification and password reset both use a 6-digit code. It lasts 15 minutes and allows 5 tries. A new one can be requested once a minute and 10 times a day, so that a code cannot be guessed by asking for many. Verifying also needs the password, so nobody can prepare an account with someone else's email and their own password.

## 25. Passwords and locking

Passwords have at least 10 characters and no other rules, and are stored as BCrypt hashes. Five wrong passwords lock the account for 15 minutes. Resetting the password unlocks it and signs out all devices.

## 26. What we reveal about accounts

Signing up says when an email is already registered, because otherwise people get stuck. Signing in and resetting a password give the same answer for unknown addresses, except that only an existing account can be locked. Signing up again replaces an account that was never verified.

## 27. Everything needs signing in unless listed

Public addresses are listed in `SecurityConfiguration`. A new endpoint is protected until it is added there.

## 28. Users can delete their account

They confirm with their password. The database then removes everything that belongs to the account, and the notification module removes its email records.

## 29. Mailpit locally, Gmail later

Mailpit runs next to the database, catches every email and shows it in the browser. When Scout is public, a separate Gmail account sends the real emails, because we have no domain of our own. Switching needs only different settings.

## 30. Emails are sent in the background

A request does not wait for its email. An email is sent only after the code is saved, and tried 3 times within about a minute, or slightly longer if the mail server does not answer. If the server restarts at that moment the email is lost, and the user asks for a new code.

## 31. What we record about emails

The address, type, status and last error, but never the code. Records are deleted after 30 days, or together with the account.

## 32. Emails do not contain the person's name

Anyone can sign up with someone else's address, so a name could be used to send them an unwanted message through Scout.

## 33. Email addresses use only plain characters

Addresses with letters such as "š" are rejected. The mail library cannot send to them correctly and could deliver a code to a different address.

## 34. Scout learns from follows

Users do not choose interests in a form. The companies they follow already show what they like, and this stays up to date by itself. Until the first follow there are no recommendations, and the website suggests following a few companies.

## 35. How recommendations are ranked

Scout counts the sectors and countries of the followed companies. A company gets 2 points for every sector it shares with a followed company, and 1 point for every followed company from the same country, because a sector says more than a country. "Other" gives no points. The best 20 are shown, newest founded first when points are equal.

## 36. How following works

Following twice changes nothing. The list comes whole, newest follow first, so the website knows which follow buttons to mark. A hidden company leaves the list, but the follow is kept in case it is shown again.

## 37. What the weekly digest contains

It shows the 10 new companies most similar to the followed ones, ranked like the recommendations, and says how many more there are. It is off until the user turns it on, and skipped when nothing matches. The first import sends no digest, because every company would be new. Companies whose name or description contains a link are left out, because anyone can edit Wikidata and the text would look like a message from Scout.

## 38. How the digest is sent

`company` announces the new companies, `personalization` finds the matches for each subscriber from `auth`, and `notification` sends the emails one after another, so they do not hold up codes. Just before each email, Scout checks that the user still wants it. If the server stops while sending, the remaining users miss that week's digest.
