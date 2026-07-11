# Publishing the GhostPoll SDK

How to release the `ghostpoll-sdk` Kotlin Multiplatform module to Maven Central.

## Coordinates

| Field    | Value                                             |
|----------|---------------------------------------------------|
| Group    | `io.github.sobuumedia`                            |
| Artifact | `ghostpoll-sdk` (+ KMP target variants)           |
| Version  | Set in `sdk/build.gradle.kts` (`version = "..."`) |

Consumers depend on it with:

```kotlin
implementation("io.github.sobuumedia:ghostpoll-sdk:0.2.5")
```

Gradle resolves the correct variant (Android AAR, JVM JAR, iOS klib, JS, Wasm) automatically.
The Gradle module is named `:ghostpoll-sdk` (its directory is still `sdk/`, remapped in
`settings.gradle.kts`), so every publication carries the `ghostpoll-sdk` artifact id.

## How it's wired

- Standard `maven-publish` + `signing` produce the signed KMP publications and POM
  (`sdk/build.gradle.kts`).
- The [`nmcp`](https://gradleup.com/nmcp/) plugin uploads those publications to the **Sonatype
  Central Portal** — the replacement for the sunset `oss.sonatype.org` OSSRH endpoint. Aggregation
  is configured in the root `build.gradle.kts`.
- `./gradlew :ghostpoll-sdk:publishToMavenLocal` works with no extra setup for local smoke tests.

## One-time setup

### 1. Sonatype Central Portal + namespace

- Sign up at https://central.sonatype.com.
- Verify the `io.github.sobuumedia` namespace (GitHub-based verification for `io.github.*`; one
  verification covers everything under that namespace).
- Generate a **user token** (Account → Generate User Token) → `CENTRAL_USERNAME` /
  `CENTRAL_PASSWORD`.

### 2. GPG signing key

```bash
gpg --gen-key
gpg --list-secret-keys --keyid-format=long
gpg --armor --export-secret-keys <KEY_ID>          # → GPG_SIGNING_KEY (armored block)
gpg --keyserver keyserver.ubuntu.com --send-keys <KEY_ID>
```

Store `GPG_SIGNING_KEY` and `GPG_SIGNING_PASSWORD` as CI secrets (the signing plugin loads them as
in-memory keys). Locally you may instead put `signingKey` / `signingPassword` and
`centralUsername` /
`centralPassword` in `~/.gradle/gradle.properties`.

## Releasing

```bash
# 1. Smoke test locally — artifacts land under
#    ~/.m2/repository/io/github/sobuumedia/ghostpoll-sdk/
./gradlew :ghostpoll-sdk:publishToMavenLocal

# 2. Publish to Maven Central via the Central Portal (signs + uploads all KMP targets)
CENTRAL_USERNAME=... CENTRAL_PASSWORD=... \
GPG_SIGNING_KEY=... GPG_SIGNING_PASSWORD=... \
./gradlew publishAggregationToCentralPortal
```

Then log in to https://central.sonatype.com → **Deployments** to review and publish the deployment.

CI runs this automatically on a version tag — see `.github/workflows/publish-sdk.yml`:

```bash
git tag sdk/v0.2.5 && git push origin sdk/v0.2.5
```

A `-SNAPSHOT` version routes to Central Snapshots (`publishAggregationToCentralPortalSnapshots`).

## Checklist before tagging

- [ ] `version` bumped in `sdk/build.gradle.kts`.
- [ ] `CHANGELOG.md` updated.
- [ ] `./gradlew :ghostpoll-sdk:publishToMavenLocal` + a sample-app smoke test pass.
- [ ] CI green on `main`.
- [ ] Tag pushed (`sdk/vX.Y.Z`).

---

## F-Droid publishing guidance

The GhostPoll API key (`gp_…` in the APK) is a **publishable, app-scoped, write-bounded
credential** — safe to commit to F-Droid source repositories.

1. **Create a dedicated F-Droid app** in the dashboard, separate from production.
2. **Leave `allowed_origins` empty** — Android apps send no `Origin` header.
3. **Set `daily_quota`** to ~5× your expected peak response volume.
4. **Rotate the key** via the dashboard if abused; the 12-hour grace window lets you ship a new
   F-Droid build without breaking in-field users.
