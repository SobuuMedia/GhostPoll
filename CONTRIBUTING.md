# Contributing to GhostPoll

Thanks for your interest in contributing!

---

## Running locally

### Prerequisites

| Tool           | Minimum version             |
|----------------|-----------------------------|
| JDK            | 17                          |
| Android Studio | Ladybug (2024.2) or later   |
| Xcode          | 15 (macOS, iOS builds only) |
| Node.js        | 18+ (web builds only)       |

### Start server + dashboard together

```bash
./gradlew dev
# Server → http://localhost:9000
# Dashboard → http://localhost:8080
```

### Run tests

```bash
./gradlew :server:test          # 54 server integration tests
./gradlew :composeApp:jvmTest   # 40 ViewModel tests
```

---

## Project structure

```
GhostPoll/
├── server/          # Ktor HTTP API
├── composeApp/      # Admin dashboard (Compose Multiplatform)
├── sdk/             # Kotlin Multiplatform SDK
├── shared/          # Shared constants
├── ghostpoll-ios-sdk/ # Swift Package Manager SDK
└── website/         # ghostpoll.dev (Next.js)
```

---

## Pull requests

1. Fork the repo and create a branch from `main`.
2. Make sure all tests pass: `./gradlew :server:test :composeApp:jvmTest`.
3. Keep PRs focused — one feature or fix per PR.
4. Open a draft PR early if you want feedback before finishing.

---

## Reporting issues

Use [GitHub Issues](../../issues). Include:

- GhostPoll version / Docker image tag
- Steps to reproduce
- Expected vs actual behaviour
- Logs if relevant
