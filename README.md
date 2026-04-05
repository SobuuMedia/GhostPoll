# GhostPoll

**Privacy-first polls & surveys for your app.** Add an in-app poll in one line of code. No user data
collected — only answers.

[![Docker](https://img.shields.io/badge/docker-ghcr.io%2Fsobuu%2Fghostpoll-blue?logo=docker)](https://github.com/sobuu/ghostpoll/pkgs/container/ghostpoll)
[![Maven Central](https://img.shields.io/maven-central/v/com.ghostpoll/sdk)](https://central.sonatype.com/artifact/com.ghostpoll/sdk)
[![npm](https://img.shields.io/npm/v/@ghostpoll/sdk)](https://www.npmjs.com/package/@ghostpoll/sdk)
[![SPM](https://img.shields.io/badge/Swift_Package_Manager-compatible-orange)](https://github.com/sobuu/ghostpoll-ios)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

---

## What is GhostPoll?

GhostPoll is an open-source, self-hostable poll platform with three parts:

| Part                | What it is                                                                      |
|---------------------|---------------------------------------------------------------------------------|
| **Server**          | Ktor HTTP API — stores polls, collects responses                                |
| **Admin dashboard** | Compose Multiplatform web app — create polls, schedule them, view results       |
| **SDK**             | Kotlin Multiplatform + native Swift — drop into your app to show polls to users |

Responses are anonymous. No cookies, no device fingerprinting, no PII.

---

## Quick start (self-hosted, Docker)

```bash
# 1. Build the admin dashboard (one-time)
./scripts/build-dashboard.sh

# 2. Copy and edit env vars
cp .env.example .env

# 3. Start
docker compose up -d
```

Open `http://localhost` — log in with the credentials from your `.env` file.

### With PostgreSQL instead of SQLite

```bash
docker compose -f docker-compose.yml -f docker-compose.postgres.yml up -d
```

### Pre-built server image (no build step)

```bash
docker pull ghcr.io/sobuu/ghostpoll:latest
```

---

## SDK integration

### Android / Kotlin Multiplatform

```kotlin
// build.gradle.kts
implementation("com.ghostpoll:sdk:0.1.0")
```

```kotlin
// Application.onCreate() — Android (pass context for SharedPreferences)
GhostPoll.init(context = this, serverUrl = "https://your-ghostpoll-server.com", apiKey = "gp_your_key")

// iOS MainViewController configure block (no context needed)
GhostPoll.init(serverUrl = "https://your-ghostpoll-server.com", apiKey = "gp_your_key")

// Wrap the composable where polls should appear (commonMain).
// Use inside a specific screen to scope polls there, or at the root for app-wide polls.
GhostPollHost { HomeScreen() }
```

### iOS (Swift Package Manager)

```swift
// Package.swift or Xcode → Add Package
.package(url: "https://github.com/sobuu/ghostpoll-ios", from: "0.1.0")
```

```swift
import GhostPoll

GhostPoll.configure(serverURL: URL(string: "https://your-ghostpoll-server.com")!)

// In your SwiftUI view
var body: some View {
    YourView()
        .ghostPoll()
}
```

### JavaScript / Web

```bash
npm install @ghostpoll/sdk
```

```ts
import { GhostPoll } from "@ghostpoll/sdk"

GhostPoll.init({ serverUrl: "https://your-ghostpoll-server.com" })
GhostPoll.mount("#ghostpoll-container")
```

---

## Hosted cloud version

Don't want to self-host? Use **[ghostpoll.dev](https://ghostpoll.dev)** — sign up, get an API key,
and point your SDK at our servers. Pay only for infrastructure, not software.

---

## Documentation

- [Self-hosting guide](https://ghostpoll.dev/docs/self-hosting) — full setup, reverse proxy, HTTPS,
  PostgreSQL
- [SETUP.md](SETUP.md) — detailed local development guide
- [SDK README](sdk/README.md) — Android, iOS, JS, WASM integration
- [Sample app](sample/) — minimal KMP app showing correct SDK integration (init + scoped
  GhostPollHost)
- [API reference](https://ghostpoll.dev/docs/api-reference) — all endpoints
- [CONTRIBUTING.md](CONTRIBUTING.md) — how to run locally and submit PRs

---

## License

MIT — see [LICENSE](LICENSE).
