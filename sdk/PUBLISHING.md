# GhostPoll SDK — Publishing Guide

Internal reference for building, testing, and releasing each SDK to its distribution channel.

---

## Table of Contents

1. [SDK overview](#sdk-overview)
2. [Prerequisites](#prerequisites)
3. [Local development / testing](#local-development--testing)
4. [Building locally](#building-locally)
5. [Running tests](#running-tests)
6. [Releasing — step by step](#releasing--step-by-step)
7. [KMP SDK → Maven Central](#kmp-sdk--maven-central)
8. [iOS SDK → Swift Package Manager](#ios-sdk--swift-package-manager)
9. [JS/WASM SDK → npm](#jswasm-sdk--npm)
10. [One-time account setup](#one-time-account-setup)
11. [GitHub Actions secrets reference](#github-actions-secrets-reference)
12. [Troubleshooting](#troubleshooting)

---

## SDK overview

There are two SDKs in this repository, distributed to three channels:

| SDK                        | Source               | Channel             | Coordinates                      |
|----------------------------|----------------------|---------------------|----------------------------------|
| Kotlin Multiplatform       | `sdk/`               | Maven Central       | `com.ghostpoll:sdk:<version>`    |
| Native iOS (Swift)         | `ghostpoll-ios-sdk/` | SPM (separate repo) | `github.com/sobuu/ghostpoll-ios` |
| JS / WASM (same KMP build) | `sdk/`               | npm                 | `@ghostpoll/sdk`                 |

The KMP SDK covers: **Android**, **JVM**, **Compose Multiplatform (iOS KMP)**, **JS**, and **WASM**.
The native iOS SDK is a standalone Swift package for apps that are not using KMP.

---

## Prerequisites

### Tools

- **JDK 17+** (required by Android Gradle plugin)
- **Android Studio** or the Android SDK command-line tools (needed to compile the Android target)
- **Xcode 15+** (needed to compile the iOS KMP targets and the Swift SDK)
- **Node.js 20+** and **npm** (needed to publish the JS artifact)
- **GPG** (needed to sign Maven artifacts locally)

### Accounts

See [One-time account setup](#one-time-account-setup) for details on creating these.

- Sonatype OSSRH account (Maven Central)
- npm account
- GitHub account with push access to `sobuu/ghostpoll` and `sobuu/ghostpoll-ios`

---

## Local development / testing

Use these workflows when you want to test the SDK from another project on the same machine
**without** going through Maven Central, npm, or SPM.

### KMP / Android / JVM — Gradle composite build (recommended)

Add an `includeBuild` block in the **consuming project's** `settings.gradle.kts`:

```kotlin
includeBuild("/absolute/path/to/GhostPoll") {
    dependencySubstitution {
        substitute(module("com.ghostpoll:sdk")).using(project(":sdk"))
    }
}
```

Gradle picks up local source changes on every build — no publish step required.

### KMP / Android / JVM — `publishToMavenLocal`

```bash
# In the GhostPoll root — repeat after each SDK change
./gradlew :sdk:publishToMavenLocal
```

In the consuming project:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenLocal()   // must be first
        mavenCentral()
    }
}

// module build.gradle.kts
dependencies {
    implementation("com.ghostpoll:sdk:0.1.0-SNAPSHOT")
}
```

> **Note** You do not need GPG signing for `publishToMavenLocal`.

### iOS Swift SDK — local path

Replace the remote URL in the consuming project's `Package.swift`:

```swift
dependencies: [
    .package(path: "/absolute/path/to/GhostPoll/ghostpoll-ios-sdk")
],
targets: [
    .target(
        name: "MyApp",
        dependencies: [.product(name: "GhostPoll", package: "ghostpoll-ios-sdk")]
    )
]
```

In Xcode: **File → Add Package Dependencies… → Add Local…** and navigate to
`ghostpoll-ios-sdk/`.

### JS/WASM — npm link

```bash
# Build the JS bundle
./gradlew :sdk:jsBrowserProductionLibraryDistribution

# Register a global symlink for the package
cd sdk/build/dist/js/productionLibrary
npm link

# In your consuming project, use the symlink instead of the registry package
cd /path/to/your/project
npm link @ghostpoll/sdk
```

Remove the link later with `npm unlink @ghostpoll/sdk` in your project.

---

## Building locally

### KMP SDK (all targets)

```bash
# Compile every target
./gradlew :sdk:assemble

# Compile only the Android release AAR
./gradlew :sdk:assembleRelease

# Compile JS production bundle
./gradlew :sdk:jsBrowserProductionLibraryDistribution
# Output: sdk/build/dist/js/productionLibrary/
```

### iOS Swift SDK

The Swift SDK has no Gradle involvement. Build it with Xcode or the Swift Package Manager CLI:

```bash
cd ghostpoll-ios-sdk
swift build
```

---

## Running tests

### KMP common tests (runs on JVM)

```bash
./gradlew :sdk:jvmTest
```

### All KMP targets (including JS)

```bash
./gradlew :sdk:allTests
```

### iOS Swift tests

```bash
cd ghostpoll-ios-sdk
swift test
```

All common tests use mock HTTP engines and an in-memory store — no server or device is required.

---

## Releasing — step by step

Every release starts from the same sequence, regardless of which channel you are publishing to:

1. **Make sure `main` is green** — all tests pass locally.
2. **Bump the version** in `sdk/build.gradle.kts` (line with `version = "..."`).
    - Use [Semantic Versioning](https://semver.org): `MAJOR.MINOR.PATCH`.
    - For an unstable/dev build append `-SNAPSHOT`: `0.2.0-SNAPSHOT`.
3. **Commit the version bump:**
   ```bash
   git add sdk/build.gradle.kts
   git commit -m "Release sdk/v0.2.0"
   ```
4. **Push a tag** — the GitHub Actions workflow triggers on `sdk/v*` tags:
   ```bash
   git tag sdk/v0.2.0
   git push origin sdk/v0.2.0
   ```

The workflow (`.github/workflows/publish-sdk.yml`) then runs three parallel jobs:

- `publish-maven` → Sonatype staging
- `publish-npm` → npm registry
- `publish-spm` → `sobuu/ghostpoll-ios` repo

After the workflow completes, you still need to **release the Sonatype staging repository**
manually (see [KMP SDK → Maven Central](#kmp-sdk--maven-central) below).

---

## KMP SDK → Maven Central

### How it works

Maven Central does not accept direct uploads. The flow is:

```
./gradlew publishAllPublicationsToSonatypeRepository
         ↓
  Sonatype staging repository
         ↓  (manual promotion)
  Maven Central (syncs within ~15 minutes)
```

### Publishing from CI (recommended)

Push a `sdk/v*` tag. The `publish-maven` job in the workflow handles the Gradle publish step
automatically.

### Publishing manually from your machine

Add your credentials to `~/.gradle/gradle.properties`:

```properties
ossrhUsername=YOUR_SONATYPE_USERNAME
ossrhToken=YOUR_SONATYPE_TOKEN
signingKey=-----BEGIN PGP PRIVATE KEY BLOCK-----\n...\n-----END PGP PRIVATE KEY BLOCK-----
signingPassword=YOUR_GPG_PASSPHRASE
```

Then run:

```bash
./gradlew :sdk:publishAllPublicationsToSonatypeRepository
```

### Promoting the staging repository (required after every release)

Publishing to Sonatype creates a *staging* repository that must be inspected and promoted before it
lands on Maven Central:

1. Log in to [s01.oss.sonatype.org](https://s01.oss.sonatype.org)
2. Go to **Staging Repositories** (left sidebar).
3. Find the `comghostpoll-XXXX` repository.
4. Click **Close** and wait for the checks to pass (signature, POM, Javadoc checks).
5. Click **Release**. Maven Central syncs within ~15 minutes.

### SNAPSHOT releases

Append `-SNAPSHOT` to `version` in `build.gradle.kts`. SNAPSHOT artifacts go directly to the
snapshot repository and do not require staging promotion. Consumers must add the snapshot repository
to their project:

```kotlin
// Consumer's settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        maven("https://s01.oss.sonatype.org/content/repositories/snapshots/")
    }
}
```

### What gets published

The KMP Gradle plugin creates one publication per target, plus a root metadata artifact:

| Publication           | Artifact ID             | Notes                                   |
|-----------------------|-------------------------|-----------------------------------------|
| `kotlinMultiplatform` | `sdk`                   | Root metadata; consumers depend on this |
| `androidRelease`      | `sdk-android`           | AAR, release variant only               |
| `jvm`                 | `sdk-jvm`               | JAR                                     |
| `iosArm64`            | `sdk-iosarm64`          | `.klib`                                 |
| `iosSimulatorArm64`   | `sdk-iossimulatorarm64` | `.klib`                                 |
| `js`                  | `sdk-js`                | `.klib`                                 |
| `wasmJs`              | `sdk-wasmjs`            | `.klib`                                 |

Consumers only ever declare `com.ghostpoll:sdk:<version>` — Gradle resolves the correct variant
automatically.

---

## iOS SDK → Swift Package Manager

### How it works

SPM resolves packages from a **git repository URL + tag**. Because `Package.swift` must be at the
root of the referenced repository, the iOS SDK lives in a separate repo:
`github.com/sobuu/ghostpoll-ios`.

The `publish-spm` job in the workflow syncs `ghostpoll-ios-sdk/` from this repo into
`sobuu/ghostpoll-ios` and creates a matching version tag there.

### Publishing from CI (recommended)

Push a `sdk/v*` tag. The workflow handles the sync automatically.

### Publishing manually

```bash
# Clone the iOS release repo
git clone git@github.com:sobuu/ghostpoll-ios.git /tmp/ghostpoll-ios

# Sync sources (Package.swift ends up at the root)
rsync -a --delete ghostpoll-ios-sdk/ /tmp/ghostpoll-ios/

cd /tmp/ghostpoll-ios
git add -A
git commit -m "Release 0.2.0"
git tag 0.2.0
git push origin main --tags
```

### Verifying the release

After the tag is pushed, anyone can resolve the package in Xcode:

- File → Add Package Dependencies…
- Enter: `https://github.com/sobuu/ghostpoll-ios`
- Select version rule: **Up to Next Major** from `0.2.0`

---

## JS/WASM SDK → npm

### How it works

The `publish-npm` job compiles the JS production bundle with Gradle, then runs `npm publish` from
the output directory.

### Publishing from CI (recommended)

Push a `sdk/v*` tag. The workflow runs `jsBrowserProductionLibraryDistribution` and publishes to npm
automatically.

### Publishing manually

```bash
# Build the JS bundle
./gradlew :sdk:jsBrowserProductionLibraryDistribution

# Publish to npm (requires npm login)
cd sdk/build/dist/js/productionLibrary
npm publish --access public
```

If you are not logged in to npm:

```bash
npm login    # prompts for username, password, OTP
```

### Package coordinates

```
Package name:  @ghostpoll/sdk
Registry:      https://registry.npmjs.org
```

---

## One-time account setup

These steps are only needed once per person (or once per CI environment).

### Sonatype OSSRH (Maven Central)

1. Register at [central.sonatype.com](https://central.sonatype.com).
2. Create a namespace claim for `com.ghostpoll`:
    - If you own the domain `ghostpoll.com`, verify via DNS TXT record.
    - Alternatively, claim `com.github.sobuu` using the GitHub verification flow.
3. Generate a **user token** (not your password) in your Sonatype account settings. You get a
   username and a token — these are `OSSRH_USERNAME` and `OSSRH_TOKEN`.

### GPG signing key

Maven Central requires all artifacts to be GPG-signed.

```bash
# Generate a new key (use RSA 4096)
gpg --full-generate-key

# List keys to find the key ID (the 16-char hex after "sec")
gpg --list-secret-keys --keyid-format LONG

# Upload the public key to a keyserver (required by Sonatype)
gpg --keyserver keyserver.ubuntu.com --send-keys YOUR_KEY_ID

# Export the private key for use in CI
gpg --armor --export-secret-keys YOUR_KEY_ID
# Copy the full output (including BEGIN/END lines) → GPG_SIGNING_KEY secret
```

Store the private key output as the `GPG_SIGNING_KEY` secret (multi-line, including the
`-----BEGIN PGP PRIVATE KEY BLOCK-----` header and footer).

### npm

1. Register at [npmjs.com](https://npmjs.com).
2. Go to **Access Tokens** → **Generate New Token** → **Automation** type.
3. Copy the token → `NPM_TOKEN` secret.

The package scope `@ghostpoll` must also be created (it is created automatically on first publish or
you can create it manually at npmjs.com).

### iOS SPM repo

1. Create a **new, empty, public** GitHub repository: `github.com/sobuu/ghostpoll-ios`.
2. In your main account settings, create a **Fine-grained Personal Access Token**:
    - Repository access: only `sobuu/ghostpoll-ios`
    - Permissions: **Contents** → Read and Write
3. Copy the token → `IOS_REPO_TOKEN` secret.

---

## GitHub Actions secrets reference

Set these in **Settings → Secrets and variables → Actions** on the `sobuu/ghostpoll` repository.

| Secret                 | Required for  | How to get it                             |
|------------------------|---------------|-------------------------------------------|
| `OSSRH_USERNAME`       | Maven Central | Sonatype user token username              |
| `OSSRH_TOKEN`          | Maven Central | Sonatype user token password              |
| `GPG_SIGNING_KEY`      | Maven Central | `gpg --armor --export-secret-keys KEY_ID` |
| `GPG_SIGNING_PASSWORD` | Maven Central | Your GPG key passphrase                   |
| `NPM_TOKEN`            | npm           | npm Automation token                      |
| `IOS_REPO_TOKEN`       | SPM           | GitHub PAT for `sobuu/ghostpoll-ios`      |

---

## Troubleshooting

### `signing key not found` during local publish

Make sure `signingKey` and `signingPassword` are in `~/.gradle/gradle.properties`. The signing block
in `build.gradle.kts` is a no-op when these values are absent, but Sonatype will reject unsigned
artifacts.

### Sonatype staging repo fails "Close" checks

Common causes:

- Missing Javadoc JAR — the KMP plugin generates these automatically; make sure no target
  compilation fails.
- Public key not on a keyserver — run `gpg --keyserver keyserver.ubuntu.com --send-keys YOUR_KEY_ID`
  and wait a few minutes.
- Missing POM fields — check that all `pom {}` fields in `build.gradle.kts` are filled in (name,
  description, url, license, developer, SCM).

### npm publish: `403 Forbidden`

The `@ghostpoll` scope might need to be created first. Run `npm login`, then
`npm publish --access public` locally once. After the scope exists, CI automation tokens will work.

### SPM: Xcode can't resolve the package

- Confirm `Package.swift` is at the **root** of `github.com/sobuu/ghostpoll-ios`, not in a
  subdirectory.
- Confirm the git tag on `ghostpoll-ios` matches the version string exactly (e.g. `0.2.0`, not
  `v0.2.0`).
- In Xcode: File → Packages → Reset Package Caches, then try again.

### iOS KMP targets fail in CI

The `publish-maven` job runs on `macos-latest` for this reason. If you change it to `ubuntu-latest`,
the `iosArm64` and `iosSimulatorArm64` compilations will fail because they require the macOS Xcode
toolchain.
