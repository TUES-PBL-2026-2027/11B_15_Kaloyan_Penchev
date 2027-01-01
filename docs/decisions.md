# Decisions

## 1. Horizontal implementation

We build by layers: database, backend, frontend, then infrastructure. This lets us focus on one technology at a time.

## 2. GitHub Flow

Each part is built on a short-lived branch and merged into `main` through a pull request. It is simple and keeps `main` working.

## 3. Merge commits

We do not squash branches when merging, so the history shows how each part was built.

## 4. Conventional Commits

Messages follow `type(scope): description`, which makes the history easy to read.
