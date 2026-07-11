# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

### Added

- **Publishable API key hardening** — the SDK API key (`gp_…`) is now safe to ship in F-Droid,
  wasm bundles, and public repositories. See `docs/security/publishable-api-key.md` for the
  full threat model.
    - **Hashed key storage** — only SHA-256 + last 4 stored; raw key never persisted.
    - **12-hour rotation grace** — old keys remain valid (capped) after rotation so in-field
      users aren't broken during a new build rollout.
    - **Active-only poll visibility** — scheduled and finished polls hidden from SDK `GET /polls`.
    - **Per-app origin allowlist** — optional per-app `allowed_origins` blocks cross-origin
      abuse for wasm/JS consumers.
    - **Per-key rate limits** — no IP tracking; rate limits keyed on key hash + install id.
    - **Daily ingest quota** per app — quota-exceeded responses routed to quarantine.
    - **Content dedup** — identical responses within 5 min collapsed.
    - **Per-install tracking** — SDK sends a per-install UUID (salt-hashed on server, never
      stored raw) for per-install throttle + ramp-up detection + revoke.
    - **Quarantine** — suspicious responses land in `responses_quarantine`; admin can
      release or discard them from the dashboard (poll card badge → quarantine screen).
    - **Audit log** — every ingest attempt recorded with disposition; no raw key/id/IP.
    - **Per-poll response cap** — optional `polls.max_responses`.
    - **No IP collection** — only a salted hash of the client IP is stored for login
      brute-force protection; the analytical path stores nothing.
- **Write-in ("Other") poll option** — polls can now offer a free-text answer.
    - **Admin dashboard** — a per-poll "Allow write-in answer" toggle on the create-poll
      screen; results show an aggregated "Other" bar plus the list of individual typed answers.
    - **SDK dialog** (KMP + Swift) — when enabled, the poll dialog shows an "Other" row with an
      inline text field on every platform (Android, iOS, wasm/JS, desktop).
    - **API** — `Poll`/`CreatePollRequest` gain `allowOther`; vote submissions gain `isFreeText`;
      `PollResults` gains `writeIns` (the collected free-text answers). SDK bumped to `0.2.0`.
    - **Database** — additive columns `polls.allow_other` and `responses.is_free_text` on both the
      Ktor (SQLite/Postgres) and PHP (MySQL) backends. See `MIGRATION_WRITEIN.md`.

---

## [1.0.0] — 2025-04-01

### Added

- **Server** — Ktor HTTP API with SQLite (default) and PostgreSQL support
- **Admin dashboard** — Compose Multiplatform web app (WebAssembly target)
    - Login with admin credentials
    - Create multi-language polls (10 languages supported)
    - Schedule polls for future release or publish immediately
    - View results inline with colored bar charts
    - Archive finished polls
- **Kotlin Multiplatform SDK** — Android, iOS, JVM, JS, WASM targets
    - Magic mode (`GhostPollHost`) — automatic poll dialog display
    - Headless mode — bring your own UI
    - Language auto-detection per platform
    - Seen poll tracking (no user data stored)
    - Single-choice and multiple-choice polls
- **Swift iOS SDK** — native Swift Package Manager distribution
- **Docker support** — `Dockerfile` + `docker-compose.yml` for one-command self-hosting
- **Security hardening** — rate limiting, CORS, security headers, input validation, 8h token TTL
- **REST API** — health check, public poll/response endpoints, admin endpoints with Bearer auth
- **94 automated tests** — 54 server integration tests + 40 ViewModel tests

### Known limitations (v1)

- Sessions are stored in-memory and lost on server restart
- No duplicate-vote prevention
- SQLite single-writer limit (~50 concurrent writers)
- Single admin account (no multi-admin or RBAC)
- No token refresh mechanism
- No API versioning (`/v1/` prefix not yet added)
- No database migration tooling
