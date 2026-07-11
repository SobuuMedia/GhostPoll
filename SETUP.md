# GhostPoll — Setup Guide

GhostPoll is a multiplatform polling system. It consists of three parts:

- **Server** — either a Ktor HTTP API (JVM/SQLite or PostgreSQL) **or** a PHP drop-in for shared
  hosting (MySQL). Both expose the same HTTP API so the dashboard and SDKs work with either.
- **Admin dashboard** — a Compose Multiplatform web app for creating and monitoring polls
- **SDK** — a Kotlin Multiplatform client library that delivers polls to end users on Android, iOS,
  Desktop, and Web

---

## Table of contents

1. [Prerequisites](#1-prerequisites)
2. [Project structure](#2-project-structure)
3. [Server setup (Ktor/Docker)](#3-server-setup)
4. [Admin dashboard setup](#4-admin-dashboard-setup)
5. [Running both together (development)](#5-running-both-together-development)
6. [SDK integration](#6-sdk-integration)
    - [Android](#61-android)
    - [iOS](#62-ios)
    - [Desktop (JVM)](#63-desktop-jvm)
    - [Web (Kotlin/WASM or Kotlin/JS)](#64-web-kotlinwasm-or-kotlinjs)
7. [API reference](#7-api-reference)
8. [Language support](#8-language-support)
9. [Configuration reference](#9-configuration-reference)
10. [Production deployment (Ktor)](#10-production-deployment)
11. [PHP shared-hosting server](#11-php-shared-hosting-server)
12. [Switching backends](#12-switching-backends)

---

## 1. Prerequisites

| Tool           | Minimum version           | Notes                                           |
|----------------|---------------------------|-------------------------------------------------|
| JDK            | 17                        | Required for the server and Android compilation |
| Android Studio | Ladybug (2024.2) or later | Includes the Kotlin plugin                      |
| Xcode          | 15                        | Required only for iOS builds                    |
| Kotlin         | 2.2.21                    | Managed by Gradle — no separate install needed  |
| Gradle         | 8.x                       | Included via `./gradlew` wrapper                |
| Node.js        | 18+                       | Required only for web development builds        |

> **macOS note:** Install JDK 17 via [sdkman](https://sdkman.io) or [Homebrew](https://brew.sh):
> ```bash
> brew install --cask temurin@17
> ```

---

## 2. Project structure

```
GhostPoll/
├── server/          # Ktor HTTP API (runs on JVM)
├── composeApp/      # Admin dashboard + multiplatform SDK entry points
│   └── src/
│       ├── commonMain/   # Shared UI and SDK logic (all platforms)
│       ├── androidMain/  # Android entry point
│       ├── iosMain/      # iOS entry point
│       ├── jvmMain/      # Desktop entry point
│       ├── jsMain/       # JS browser entry point
│       └── wasmJsMain/   # WebAssembly browser entry point
├── shared/          # Shared constants (SERVER_PORT, etc.)
└── build.gradle.kts # Root build — defines the `dev` convenience task
```

---

## 3. Server setup

### 3.1 Clone and build

```bash
git clone <repo-url>
cd GhostPoll
./gradlew :server:build
```

### 3.2 Environment variables

The server reads two mandatory environment variables at startup. If they are not set it falls back
to **insecure defaults** (`admin` / `ghostpoll`) and logs a warning — never use the defaults in
production.

| Variable         | Description                            | Default (insecure)  |
|------------------|----------------------------------------|---------------------|
| `ADMIN_USERNAME` | Username for the admin dashboard login | `admin`             |
| `ADMIN_PASSWORD` | Password for the admin dashboard login | `ghostpoll`         |
| `ALLOWED_ORIGIN` | CORS origin allowed to call the API    | *(any host in dev)* |

Set them for the current shell session:

```bash
export ADMIN_USERNAME=yourname
export ADMIN_PASSWORD=a-strong-password
export ALLOWED_ORIGIN=https://your-dashboard.example.com  # production only
```

Or inline with the Gradle command:

```bash
ADMIN_USERNAME=yourname ADMIN_PASSWORD=a-strong-password ./gradlew :server:run
```

### 3.3 Run the server

```bash
./gradlew :server:run
```

The server starts on **port 8081** and creates `survey.db` (SQLite) in the current working directory
on first run.

To verify it is running:

```bash
curl http://localhost:8081/health
# → {"status":"ok"}
```

### 3.4 Database

By default the server uses **SQLite** stored in `survey.db`. The schema is created automatically on
startup — no migration step is required for a fresh install.

To switch to **PostgreSQL** (recommended for production), change the connection URL in
`DatabaseFactory.init()`:

```kotlin
// server/src/main/kotlin/com/sobuu/ghostpoll/db/DatabaseFactory.kt
DatabaseFactory.init("jdbc:postgresql://host:5432/ghostpoll?user=…&password=…")
```

The PostgreSQL JDBC driver is already included in the build.

### 3.5 Run the server tests

```bash
./gradlew :server:test
```

Tests use an isolated **in-memory SQLite** database so they do not affect `survey.db`.

---

## 4. Admin dashboard setup

The admin dashboard is a Compose Multiplatform web app compiled to WebAssembly (faster) or
JavaScript.

### 4.1 Development build (hot reload)

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

This starts a webpack dev server on **port 8080**. Open `http://localhost:8080` in your browser. The
dashboard calls the API at `http://localhost:8081` (see `PollClient.BASE_URL`).

For a JS target instead of WASM:

```bash
./gradlew :composeApp:jsBrowserDevelopmentRun
```

### 4.2 Production build

```bash
./gradlew :composeApp:wasmJsBrowserDistribution
```

Output is placed in `composeApp/build/dist/wasmJs/productionExecutable/`. Serve those static files
from any web server (Nginx, Caddy, S3 + CloudFront, etc.).

### 4.3 Desktop build (optional)

The admin dashboard can also run as a native desktop application:

```bash
./gradlew :composeApp:run          # run from source
./gradlew :composeApp:packageDmg   # macOS
./gradlew :composeApp:packageMsi   # Windows
./gradlew :composeApp:packageDeb   # Linux
```

---

## 5. Running both together (development)

A convenience Gradle task starts the server and the web dashboard in parallel:

```bash
ADMIN_USERNAME=yourname ADMIN_PASSWORD=yourpassword ./gradlew dev
```

This is equivalent to running `:server:run` and `:composeApp:wasmJsBrowserDevelopmentRun` in two
separate terminals. Press **Ctrl+C** once to stop both processes.

---

## Security configuration

### API key storage

API keys are stored as SHA-256 hashes — the raw `gp_…` key is never persisted to disk.
The key is shown once at app creation and again at rotation. The "Reveal" button now
shows only the last 4 characters.

### Key rotation grace period

Rotating a key places the old key in a 12-hour grace table (`app_api_keys_previous`).
During the window, the old key is accepted (writes capped). After 12 hours it is
rejected. This keeps real users working while a new app build ships.

### Rate limit secret

The only place the server touches a client IP is dashboard login throttling. The IP is
never stored raw — it is salted with `RATE_LIMIT_SECRET` and SHA-256 hashed. Generate:

```bash
php -r 'echo bin2hex(random_bytes(32));'
```

Set in `config.php` (PHP) or `RATE_LIMIT_SECRET` env var (Ktor). Never commit.

### Per-app daily quota

Default 10000 responses/day per app. Exceeded responses go to quarantine (the dashboard
shows a ⚠ badge on affected polls). Admins can release or discard from the quarantine
screen.

### Per-app origin allowlist

For wasm/JS consumers, set `apps.allowed_origins` (comma-separated). Leave empty/`NULL`
for mobile-only apps.

### Per-install identity

The SDK generates a random UUID per install, persisted on-device, sent as
`X-GhostPoll-Install`. Salt-hashed on server (per-app `install_salt`), never stored
raw. Salt rotates on key rotation.

### Full threat model

[`docs/security/publishable-api-key.md`](docs/security/publishable-api-key.md)

---

## 6. SDK integration

`PollClient` is the entry point for all SDK operations. It is defined in `composeApp/src/commonMain`
and works on every supported platform. The only difference between platforms is which HTTP engine is
passed at initialisation.

### What the SDK does

- Fetches **active polls** for the device language — only polls that have a translation matching the
  requested language are returned.
- Submits **vote responses** on behalf of the user.
- Requires no authentication — all public endpoints are open.

### 6.1 Android

**1. Add the dependency** to your app's `build.gradle.kts`:

```kotlin
// The composeApp module already contains PollClient.
// If you are integrating into a separate app, publish the module or
// add it as a local composite build dependency.
implementation(project(":composeApp"))
// Ktor OkHttp engine
implementation("io.ktor:ktor-client-okhttp:3.3.2")
```

**2. Initialise the client** once, before making any calls — typically in `Application.onCreate()`or
`Activity.onCreate()`:

```kotlin
import com.sobuu.ghostpoll.PollClient
import io.ktor.client.engine.okhttp.OkHttp

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        PollClient.init(OkHttp.create())
    }
}
```

**3. Fetch polls for the device language:**

```kotlin
import com.sobuu.ghostpoll.PollClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

val deviceLanguage = Locale.getDefault().language  // e.g. "en", "es", "de"

CoroutineScope(Dispatchers.IO).launch {
    val polls = PollClient.fetchPolls(language = deviceLanguage)
    // polls only contains entries that have a translation in deviceLanguage.
    // If the device language is not supported, the list is empty.
}
```

**4. Submit a vote:**

```kotlin
CoroutineScope(Dispatchers.IO).launch {
    PollClient.submitResponse(
        pollId  = poll.id,
        answer  = selectedOption,
        language = deviceLanguage
    )
}
```

### 6.2 iOS

**1. Add the XCFramework** to your Xcode project.

Build the framework:

```bash
./gradlew :composeApp:assembleReleaseXCFramework
```

The output is in `composeApp/build/XCFrameworks/release/ComposeApp.xcframework`. Drag it into your
Xcode project and add it under *Frameworks, Libraries, and Embedded Content*.

**2. Expose a Swift-friendly wrapper** in your Kotlin iOS source set:

```kotlin
// composeApp/src/iosMain/kotlin/com/sobuu/ghostpoll/GhostPollSDK.kt
import io.ktor.client.engine.darwin.Darwin

object GhostPollSDK {
    fun initialize() {
        PollClient.init(Darwin.create())
    }

    suspend fun fetchPolls(language: String) =
        PollClient.fetchPolls(language = language)

    suspend fun submitResponse(pollId: String, answer: String, language: String) =
        PollClient.submitResponse(pollId, answer, language)
}
```

**3. Call from Swift:**

```swift
import ComposeApp

// In AppDelegate or @main struct
GhostPollSDK.shared.initialize()

// Fetch polls (use a coroutine bridge or the provided async helper)
GhostPollSDK.shared.fetchPolls(language: Locale.current.language.languageCode ?? "en") { polls, error in
    // display polls
}
```

> **Note:** The device language tag must match one of the supported languages (
> see [Section 8](#8-language-support)). If the device language is unsupported or no poll has been
> translated into it, an empty list is returned.

### 6.3 Desktop (JVM)

```kotlin
import com.sobuu.ghostpoll.PollClient
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.runBlocking

fun main() {
    PollClient.init(CIO.create())

    val polls = runBlocking {
        PollClient.fetchPolls(language = "en")
    }

    polls.forEach { println(it.translations.first().question) }
}
```

### 6.4 Web (Kotlin/WASM or Kotlin/JS)

For web targets, use `initDefault()` instead of `init(engine)` — Ktor selects the correct
browser-native engine automatically.

```kotlin
import com.sobuu.ghostpoll.PollClient

// Call once before any fetch
PollClient.initDefault()

// Fetch polls (inside a coroutine or LaunchedEffect)
val polls = PollClient.fetchPolls(language = "en")
```

In a Compose Multiplatform web app:

```kotlin
@Composable
fun PollWidget() {
    var polls by remember { mutableStateOf(emptyList<Poll>()) }

    LaunchedEffect(Unit) {
        polls = PollClient.fetchPolls(language = "en")
    }

    polls.forEach { poll ->
        val translation = poll.translations.first()
        Text(translation.question)
        translation.options.forEach { option ->
            Button(onClick = {
                // submit vote
            }) { Text(option) }
        }
    }
}
```

---

## 7. API reference

All endpoints are served from `http://<host>:8081`.

### Public endpoints

#### `GET /health`

Returns server status. Useful for load balancer health checks.

```
200 OK
{"status":"ok"}
```

---

#### `GET /polls`

Returns all **active** polls. Optionally filtered by language.

| Query parameter | Type   | Description                                                                                  |
|-----------------|--------|----------------------------------------------------------------------------------------------|
| `lang`          | string | IETF language tag. If provided, only polls with a translation in this language are returned. |

```
GET /polls?lang=es

200 OK
[
  {
    "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
    "translations": [
      {
        "language": "es",
        "question": "¿Cuál es tu color favorito?",
        "options": ["Rojo", "Azul", "Verde"]
      }
    ],
    "duration": 24,
    "scheduledAt": 1700000000000,
    "expiresAt": 1700086400000,
    "status": "active"
  }
]
```

**Status values:**

| Value       | Meaning                           |
|-------------|-----------------------------------|
| `scheduled` | Poll has not started yet          |
| `active`    | Poll is currently accepting votes |
| `finished`  | Poll has expired                  |

> The SDK should only present `active` polls to end users. `scheduled` and `finished` polls are
> returned by this endpoint but should be filtered client-side if needed.

---

#### `POST /polls/{id}/responses`

Submit a vote. Rate limited to **30 requests per minute** per client.

```
POST /polls/3fa85f64-5717-4562-b3fc-2c963f66afa6/responses
Content-Type: application/json

{
  "pollId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "answer": "Azul",
  "language": "es"
}

200 OK
{"status":"ok"}
```

| Field      | Type   | Required | Description                                           |
|------------|--------|----------|-------------------------------------------------------|
| `pollId`   | string | Yes      | UUID of the poll                                      |
| `answer`   | string | Yes      | Exact text of the chosen option (1–200 chars)         |
| `language` | string | No       | IETF tag of the respondent's device (default: `"en"`) |

---

### Admin endpoints

All admin endpoints require a `Bearer` token obtained via `/auth/login`.

```
Authorization: Bearer <token>
```

---

#### `POST /auth/login`

Authenticates with admin credentials. Rate limited to **10 requests per minute**.

```
POST /auth/login
Content-Type: application/json

{
  "username": "yourname",
  "password": "yourpassword"
}

200 OK
{"token":"550e8400-e29b-41d4-a716-446655440000"}
```

Tokens expire after **8 hours**.

---

#### `GET /admin/polls`

Returns all polls in all languages (no language filter applied).

```
GET /admin/polls
Authorization: Bearer <token>

200 OK
[ /* array of Poll objects with all translations */ ]
```

---

#### `POST /admin/polls`

Creates a new poll.

```
POST /admin/polls
Authorization: Bearer <token>
Content-Type: application/json

{
  "translations": [
    {
      "language": "en",
      "question": "What is your favourite colour?",
      "options": ["Red", "Blue", "Green"]
    },
    {
      "language": "es",
      "question": "¿Cuál es tu color favorito?",
      "options": ["Rojo", "Azul", "Verde"]
    }
  ],
  "duration": 24,
  "scheduledAt": 1700000000000
}

200 OK
{ /* created Poll object */ }
```

| Field                     | Type    | Constraints                                 |
|---------------------------|---------|---------------------------------------------|
| `translations`            | array   | At least 1 item                             |
| `translations[].language` | string  | Must be one of the supported language codes |
| `translations[].question` | string  | 1–500 characters                            |
| `translations[].options`  | array   | 2–10 items, each 1–200 characters           |
| `duration`                | integer | 1–168 hours (default: 24)                   |
| `scheduledAt`             | long    | Unix epoch milliseconds                     |

---

#### `GET /admin/polls/{id}/results`

Returns the vote counts for a poll.

```
GET /admin/polls/3fa85f64-5717-4562-b3fc-2c963f66afa6/results
Authorization: Bearer <token>

200 OK
{
  "pollId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "results": {
    "Red": 42,
    "Blue": 91,
    "Green": 17
  }
}
```

---

### Error responses

All errors follow the same envelope:

```json
{
  "error": "Human-readable message"
}
```

| HTTP status | Meaning                                                  |
|-------------|----------------------------------------------------------|
| `400`       | Validation error (missing field, invalid language, etc.) |
| `401`       | Missing or invalid token                                 |
| `429`       | Rate limit exceeded                                      |
| `500`       | Internal server error                                    |

---

## 8. Language support

The following IETF language tags are accepted by the server for both poll translations and vote
submissions:

| Code | Language   |
|------|------------|
| `en` | English    |
| `es` | Spanish    |
| `fr` | French     |
| `de` | German     |
| `pt` | Portuguese |
| `it` | Italian    |
| `zh` | Chinese    |
| `ja` | Japanese   |
| `ko` | Korean     |
| `ar` | Arabic     |

**How language filtering works:**

When the SDK calls `GET /polls?lang=de`, the server returns **only polls that have a German
translation**. Polls created with only English or Spanish translations will not appear for
German-speaking devices. This means:

- A poll must be explicitly translated into a language to be delivered to users of that language.
- If a device's language is not in the supported list (e.g. `nl`), no polls are returned.
- The SDK should pass the device's primary language code (e.g. `Locale.getDefault().language` on
  Android).

---

## 9. Configuration reference

### `PollClient.BASE_URL`

The base URL the SDK points to. Change this before calling `init()` or `initDefault()` if your
server is not on `localhost`:

```kotlin
// composeApp/src/commonMain/kotlin/com/sobuu/ghostpoll/PollClient.kt
const val BASE_URL = "https://api.yourserver.com"
```

### `shared/src/commonMain/kotlin/com/sobuu/ghostpoll/Constants.kt`

```kotlin
const val SERVER_PORT = 8081
```

### Server environment variables

| Variable         | Required      | Description                                               |
|------------------|---------------|-----------------------------------------------------------|
| `ADMIN_USERNAME` | Yes (in prod) | Admin dashboard username                                  |
| `ADMIN_PASSWORD` | Yes (in prod) | Admin dashboard password                                  |
| `ALLOWED_ORIGIN` | Yes (in prod) | CORS allowed origin, e.g. `https://dashboard.example.com` |

---

## 10. Production deployment

### 10.1 Server

**Build a fat JAR:**

```bash
./gradlew :server:buildFatJar
```

The output is at `server/build/libs/server-all.jar`.

**Run it:**

```bash
ADMIN_USERNAME=yourname \
ADMIN_PASSWORD=a-strong-password \
ALLOWED_ORIGIN=https://your-dashboard.example.com \
java -jar server/build/libs/server-all.jar
```

The server binds to `0.0.0.0:8081`. Place it behind a reverse proxy (Nginx, Caddy) that handles TLS
termination and forwards HTTPS traffic to port 8081.

**Minimal Nginx config:**

```nginx
server {
    listen 443 ssl;
    server_name api.example.com;

    ssl_certificate     /etc/ssl/certs/api.example.com.crt;
    ssl_certificate_key /etc/ssl/private/api.example.com.key;

    location / {
        proxy_pass http://127.0.0.1:8081;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

### 10.2 Database

For a single-server deployment, the default SQLite database is sufficient. For multi-instance or
high-concurrency deployments, switch to PostgreSQL:

1. Provision a PostgreSQL database.
2. Update `DatabaseFactory.init()` with the JDBC URL:

```kotlin
DatabaseFactory.init(
    "jdbc:postgresql://db-host:5432/ghostpoll?user=ghostpoll&password=secret"
)
```

3. The schema is created automatically on startup.

### 10.3 Admin dashboard

Build the production static files:

```bash
./gradlew :composeApp:wasmJsBrowserDistribution
```

Upload `composeApp/build/dist/wasmJs/productionExecutable/` to your static hosting of choice (Nginx,
S3 + CloudFront, Netlify, etc.).

Update `PollClient.BASE_URL` to point to your production server URL before building.

### 10.4 SDK — pointing to production

Before shipping the SDK in a client app, set `BASE_URL` to the production server:

```kotlin
// PollClient.kt
const val BASE_URL = "https://api.example.com"
```

Then rebuild the Android AAR / iOS XCFramework and distribute it.

### 10.5 Known limitations (v1)

| # | Limitation                    | Impact                                                    |
|---|-------------------------------|-----------------------------------------------------------|
| 1 | Sessions are stored in memory | All users are logged out when the server restarts         |
| 2 | No duplicate-vote prevention  | A user can vote more than once                            |
| 3 | SQLite single-writer lock     | Not suitable for more than ~50 concurrent writers         |
| 4 | Single admin account          | No multi-user or role-based access control                |
| 5 | No token refresh              | Admin session expires after 8 hours with no renewal       |
| 6 | No API versioning             | Breaking changes affect all connected clients immediately |
| 7 | No database migration tooling | Schema changes require a manual migration script          |

---

## 11. PHP shared-hosting server

The `php-hosting/` directory contains a single-file PHP implementation of the same API served by
the Ktor server. It is designed for **shared hosting** environments (Hostinger, Bluehost, etc.)
where you cannot run a JVM process but can deploy PHP files and create a MySQL database.

The PHP server is **API-compatible** with the Ktor server — the dashboard and all SDKs work with
either without any code changes beyond selecting the active backend (see
[Section 12](#12-switching-backends)).

### 11.1 Prerequisites

| Requirement | Minimum version | Notes                                                                          |
|-------------|-----------------|--------------------------------------------------------------------------------|
| PHP         | 8.1             | Needs `pdo`, `pdo_mysql`, `json` extensions (enabled by default on most hosts) |
| MySQL       | 5.7 / 8.x       | MariaDB 10.3+ also works                                                       |
| Web server  | Apache / Nginx  | Apache with `mod_rewrite` is typical on shared hosts                           |

### 11.2 Files

| File                 | Purpose                                                    |
|----------------------|------------------------------------------------------------|
| `index.php`          | Complete API server — all routes in one file               |
| `db.php`             | PDO connection factory (included by `index.php`)           |
| `config.php`         | Your credentials — **git-ignored, never commit this file** |
| `config.example.php` | Template to copy and fill in — safe to commit              |
| `schema.sql`         | MySQL schema — run once to create the tables               |

### 11.3 Database setup

**1. Create a MySQL database** in your hosting control panel (cPanel, Plesk, etc.). Note the host,
database name, username, and password.

**2. Import the schema.** In phpMyAdmin (or via the MySQL CLI), run:

```sql
SOURCE /path/to/schema.sql;
```

Or paste the contents of `php-hosting/schema.sql` into the phpMyAdmin SQL tab and execute it.

The schema creates five tables: `polls`, `poll_translations`, `responses`, `sessions`, and
`login_attempts`.

### 11.4 Configuration

Copy the example config and fill in your values:

```bash
cp php-hosting/config.example.php php-hosting/config.php
```

Edit `config.php`:

```php
define('DB_HOST', 'your-db-host');           // e.g. 'localhost' or from your hosting panel
define('DB_NAME', 'your_database_name');
define('DB_USER', 'your_database_user');
define('DB_PASS', 'your_strong_password');
define('DB_CHARSET', 'utf8mb4');

define('ADMIN_USERNAME', 'admin');
define('ADMIN_PASSWORD', 'a-strong-password');

// Set to your dashboard URL in production:
define('ALLOWED_ORIGIN', 'https://your-dashboard.example.com');
```

> **Security:** `config.php` is listed in `.gitignore` and must never be committed. Your
> credentials exist only on the server.

### 11.5 Deployment to shared hosting

**Option A — File manager / FTP**

1. Upload the four files (`index.php`, `db.php`, `config.php`, `schema.sql`) to a directory on
   your host — for example `public_html/api/` or a subdomain like `api.example.com/`.
2. Make sure the directory is web-accessible.

**Option B — Git pull on the server**

If your host supports SSH and git:

```bash
cd ~/public_html
git clone <repo-url> ghostpoll-api
cp ghostpoll-api/php-hosting/* api/
# then edit api/config.php
```

### 11.6 URL rewriting (Apache)

For the URL routing in `index.php` to work, all requests must be forwarded to `index.php`. On
Apache, create an `.htaccess` file in the same directory as `index.php`:

```apacheconf
RewriteEngine On
RewriteCond %{REQUEST_FILENAME} !-f
RewriteCond %{REQUEST_FILENAME} !-d
RewriteRule ^ index.php [QSA,L]
```

On Nginx (if you control the server config):

```nginx
location / {
    try_files $uri $uri/ /index.php?$query_string;
}
```

### 11.7 Verifying the deployment

Once deployed, check that the server is running:

```bash
curl https://api.example.com/health
# → {"status":"ok"}
```

Then try logging in:

```bash
curl -X POST https://api.example.com/auth/login \
     -H 'Content-Type: application/json' \
     -d '{"username":"admin","password":"your-password"}'
# → {"token":"..."}
```

### 11.8 Differences from the Ktor server

| Aspect                     | Ktor server                    | PHP server                             |
|----------------------------|--------------------------------|----------------------------------------|
| Database                   | SQLite (default) or PostgreSQL | MySQL / MariaDB only                   |
| Session storage            | In-memory (lost on restart)    | DB-backed (survives restarts)          |
| Token format               | UUID v4                        | 64-char hex (256-bit random)           |
| Rate limiting              | In-memory sliding window       | DB-backed sliding window (same limits) |
| Port                       | 8081                           | Standard 80/443 via web server         |
| `DELETE /admin/polls/{id}` | Not implemented in v1          | Implemented                            |
| Requires JVM               | Yes                            | No                                     |

The API surface (request/response shapes) is identical. The dashboard and SDKs cannot tell the
difference at runtime.

---

## 12. Switching backends

Both the admin dashboard and the SDK read their server URL from a single constant in
`PollClient.kt`:

```kotlin
// composeApp/src/commonMain/kotlin/com/sobuu/ghostpoll/PollClient.kt

/** Change this to switch which server the dashboard and SDKs talk to. */
val ACTIVE_BACKEND = ServerBackend.PHP   // or ServerBackend.KTOR
```

| Value                | Server URL used                       | When to use                             |
|----------------------|---------------------------------------|-----------------------------------------|
| `ServerBackend.KTOR` | `/api` (same-origin nginx proxy)      | Docker stack (default), self-hosted JVM |
| `ServerBackend.PHP`  | `https://your-ghostpoll-host.example` | PHP shared hosting                      |

`ServerBackend.KTOR` is the default. In the Docker stack the dashboard and API share an origin, so
`/api` is proxied by nginx to the Ktor server. To point either backend at a custom URL, edit the
corresponding constant directly:

```kotlin
private const val KTOR_BASE_URL = "/api"                            // ← or "http://localhost:8081" for local dev
private const val PHP_BASE_URL = "https://your-ghostpoll-host.example"  // ← change for your PHP host
```

After changing `ACTIVE_BACKEND` or a URL constant, rebuild the dashboard and any SDK targets that
embed the URL at compile time:

```bash
# Rebuild the web dashboard
./gradlew :composeApp:wasmJsBrowserDistribution

# Rebuild the Android SDK (if distributed as an AAR)
./gradlew :composeApp:assembleRelease

# Rebuild the iOS XCFramework
./gradlew :composeApp:assembleReleaseXCFramework
```
