# GhostPoll — Pre-Release Checklist

Use this document before every production deployment. Each item must be
explicitly verified by the engineer performing the release.

---

## 1. Security

### Credentials & Auth

- [ ] `ADMIN_USERNAME` environment variable is set (non-default, non-trivial value)
- [ ] `ADMIN_PASSWORD` environment variable is set (strong password, not "ghostpoll")
- [ ] Application startup logs show no `[WARN]` about missing credentials
- [ ] Token TTL (`TOKEN_TTL_MS`, currently 8 h) is appropriate for your threat model
- [ ] Verify that `POST /auth/login` rejects `admin` / `ghostpoll` after env vars are set

### Transport Security

- [ ] Ktor server is **not** directly exposed on a public port — it sits behind a reverse proxy (
  Nginx, Caddy, or similar)
- [ ] Reverse proxy is configured with a valid TLS certificate (e.g. Let's Encrypt)
- [ ] `HTTPS` is enforced; HTTP → HTTPS redirect is in place
- [ ] `PollClient.BASE_URL` in the frontend build points to `https://your-domain.com` (not
  `http://localhost:8081`)

### CORS

- [ ] `ALLOWED_ORIGIN` environment variable is set to the exact production frontend origin (e.g.
  `https://polls.example.com`)
- [ ] `anyHost()` fallback is confirmed **not** active in production (check startup log — it only
  appears when `ALLOWED_ORIGIN` is unset)

### Rate Limiting

- [ ] Login rate limit (10 req/min) is appropriate — tune in `Application.kt` if needed
- [ ] Response submission rate limit (30 req/min) is appropriate
- [ ] Consider IP-based rate limiting at the reverse-proxy layer for additional protection

### Headers

- [ ] Confirm `X-Content-Type-Options: nosniff` is present in production responses
- [ ] Confirm `X-Frame-Options: DENY` is present
- [ ] Consider adding `Content-Security-Policy` header at the reverse-proxy level

---

## 2. Database

- [ ] Decide on persistence strategy:
    - **SQLite** (default) — acceptable for low-traffic, single-server deployments; `survey.db` must
      be on a persistent volume
    - **PostgreSQL** — required for multi-instance deployments; update `DatabaseFactory.init()` URL
      and driver
- [ ] Database file / server is **not** in a publicly web-accessible directory
- [ ] Database backup strategy is documented and tested (e.g. nightly `sqlite3 survey.db .dump`)
- [ ] No leftover `survey.db` from development in the repository

---

## 3. Build

- [ ] Frontend built with the **production** webpack task:
  `./gradlew :composeApp:wasmJsBrowserProductionWebpack`
- [ ] Server packaged as a fat JAR: `./gradlew :server:buildFatJar`
- [ ] Version number in `composeApp/build.gradle.kts` (`versionName`) updated
- [ ] No `TODO` / `FIXME` comments left in production code paths
- [ ] No `println` / `System.out.println` debug statements in server code (use `log.*` only)

---

## 4. Tests

- [ ] **All server tests pass**: `./gradlew :server:test`
- [ ] **All client tests pass**: `./gradlew :composeApp:jvmTest`
- [ ] No test failures or skipped tests without documented reason
- [ ] Manual end-to-end smoke test:
    1. Open the web dashboard
    2. Log in with production credentials
    3. Create a poll (at least one language, 2 options, "Release" immediately)
    4. Confirm the poll appears in "Active polls"
    5. Submit a response via `curl` or the public endpoint
    6. Verify the vote count increments in the results view
    7. Log out — confirm redirect to login

---

## 5. Infrastructure

- [ ] Server process runs as a **non-root user**
- [ ] Firewall rules: only ports 80 and 443 are publicly accessible; port 8081 is not
- [ ] Health check endpoint is reachable: `GET /health` → `{"status":"ok"}`
- [ ] Health check is registered in the load balancer / Docker HEALTHCHECK
- [ ] Process manager configured (systemd, Docker restart policy, or similar) to auto-restart on
  crash
- [ ] Application logs are forwarded to a persistent log store (CloudWatch, Loki, Papertrail, etc.)

---

## 6. Monitoring

- [ ] Alerting configured on application error rate (5xx responses)
- [ ] Alerting configured on server unreachable (health check failing)
- [ ] Log retention policy is set (minimum 30 days recommended)

---

## 7. Known Limitations (v1 — document, do not block release)

These items are known technical debt. They do **not** block a v1 release but
should be addressed before significant scale:

| # | Issue                                                         | Impact                                    |
|---|---------------------------------------------------------------|-------------------------------------------|
| 1 | In-memory session store — all sessions lost on server restart | Users are logged out on deploy            |
| 2 | No duplicate-vote prevention                                  | Respondents can vote multiple times       |
| 3 | SQLite single-writer concurrency                              | Not suitable for > ~50 concurrent writers |
| 4 | Single admin account                                          | No multi-admin or role-based access       |
| 5 | No refresh token / token rotation                             | Session expires after 8 h with no refresh |
| 6 | No API versioning (missing `/v1/` prefix)                     | Breaking changes affect all clients       |
| 7 | No database migration tooling                                 | Schema changes require manual migration   |

---

## Sign-off

| Role     | Name | Date | Signed |
|----------|------|------|--------|
| Engineer |      |      | ☐      |
| Reviewer |      |      | ☐      |
