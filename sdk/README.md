# GhostPoll SDK

Embed live polls into your app with one line of code, or build a fully custom UI with the headless
API.

---

## Table of Contents

- [How it works](#how-it-works)
- [Installation](#installation)
    - [Android & KMP (Gradle)](#android--kmp-gradle)
    - [iOS — SwiftUI & UIKit (SPM)](#ios--swiftui--uikit-spm)
    - [Web — JS / WASM (npm)](#web--js--wasm-npm)
- [Quick start](#quick-start)
    - [Android (Jetpack Compose)](#android-jetpack-compose)
    - [Android (XML + Fragments)](#android-xml--fragments)
    - [iOS (SwiftUI)](#ios-swiftui)
    - [iOS (UIKit)](#ios-uikit)
    - [Compose Multiplatform (KMP)](#compose-multiplatform-kmp)
- [Headless mode — custom UI](#headless-mode--custom-ui)
    - [Android / KMP (Kotlin)](#android--kmp-kotlin)
    - [iOS (Swift)](#ios-swift)
- [Configuration reference](#configuration-reference)
- [Supported languages](#supported-languages)
- [How polls are shown](#how-polls-are-shown)
- [API reference](#api-reference)
    - [Kotlin API](#kotlin-api)
    - [Swift API](#swift-api)

---

## How it works

The GhostPoll SDK connects to your GhostPoll server, fetches polls that are currently active, and
presents them to the user. It tracks which polls each user has already seen (stored locally on the
device) so the same poll is never shown twice.

There are two modes:

- **Magic mode** — the SDK handles everything: fetching, displaying, and submitting. You add one
  line to your app.
- **Headless mode** — the SDK fetches and submits, you build the UI. Useful when you need the poll
  to match your design system exactly.

---

## Installation

### Local development (without publishing)

Use this when you want to consume the SDK from another project on the same machine for testing,
without going through Maven Central, npm, or SPM.

#### KMP / Android / JVM — Gradle composite build (recommended)

In the **consuming project's** `settings.gradle.kts`, add an `includeBuild` block pointing at the
GhostPoll root and substituting the published coordinates with the local `:sdk` project:

```kotlin
includeBuild("/absolute/path/to/GhostPoll") {
  dependencySubstitution {
    substitute(module("io.github.sobuumedia:ghostpoll-sdk")).using(project(":ghostpoll-sdk"))
  }
}
```

Gradle compiles the local source directly on every build — no publish step required.

#### KMP / Android / JVM — `publishToMavenLocal`

If a composite build is not practical, publish a snapshot to your local Maven repository:

```bash
# In the GhostPoll root
./gradlew :ghostpoll-sdk:publishToMavenLocal
```

Then in the consuming project, add `mavenLocal()` as the first repository:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
  repositories {
    mavenLocal()
    mavenCentral()
  }
}
// module build.gradle.kts
dependencies {
  implementation("io.github.sobuumedia:ghostpoll-sdk:0.2.6-SNAPSHOT")
}
```

Re-run `publishToMavenLocal` whenever you change the SDK.

#### iOS Swift SDK — local path

In the consuming project's `Package.swift`, replace the remote URL with a local file path:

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

In Xcode you can also use **File → Add Package Dependencies… → Add Local…** and navigate to
`ghostpoll-ios-sdk/`.

#### JS/WASM SDK — npm link

```bash
# Build the JS bundle
./gradlew :ghostpoll-sdk:jsBrowserProductionLibraryDistribution

# Register a global symlink
cd sdk/build/dist/js/productionLibrary
npm link

# In your consuming project, use the symlink instead of the registry package
cd /path/to/your/project
npm link @ghostpoll/sdk
```

Remove the link later with `npm unlink @ghostpoll/sdk` in your project.

---

### Android & KMP (Gradle)

The library is published to Maven Central. Add the dependency to your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("io.github.sobuumedia:ghostpoll-sdk:0.2.5")
}
```

For Kotlin Multiplatform projects, declare it in `commonMain`:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.sobuumedia:ghostpoll-sdk:0.2.5")
        }
    }
}
```

Gradle resolves the correct variant (Android AAR, JVM JAR, iOS klib, etc.) automatically based on
your build targets.

#### KMP with a shared library module (monorepo / multi-module)

If your project is split into a shared KMP library (e.g. `:composeApp`) and a thin Android app
module (e.g. `:androidApp`) that depends on it, you only need to declare the SDK **once**.

In the **shared library module**, use `api(...)` instead of `implementation(...)`:

```kotlin
// composeApp/build.gradle.kts
kotlin {
  sourceSets {
    commonMain.dependencies {
      api("io.github.sobuumedia:ghostpoll-sdk:0.2.5")   // ← api, not implementation
    }
  }
}
```

`api` exposes the SDK on the compile classpath of any module that depends on `:composeApp`, so the
Android app module can call `GhostPoll.init(context, ...)` without a second dependency declaration:

```kotlin
// androidApp/build.gradle.kts
dependencies {
  implementation(projects.composeApp)
  // no separate GhostPoll SDK entry needed
}
```

> **When to use `implementation` vs `api`**
>
> Use `implementation` (the default) when the SDK is an internal detail of the shared module and
> consuming modules don't need to reference its types directly. Use `api` when consuming modules
> need to call SDK APIs (e.g., `GhostPoll.init`) or reference SDK types in their own code. For
> most GhostPoll integrations — where only the shared module uses `GhostPollHost` and the app
> module calls `GhostPoll.init` — `api` is the right choice.

**Minimum requirements:**

- Android: `minSdk 24`, JDK 17
- KMP: Kotlin 2.0+, Compose Multiplatform 1.7+

### iOS — SwiftUI & UIKit (SPM)

The native Swift SDK is distributed as a Swift Package from its own repository.

**In Xcode:**

1. File → Add Package Dependencies…
2. Enter the URL: `https://github.com/sobuu/ghostpoll-ios`
3. Set the version rule to **Up to Next Major** from `0.1.0`.
4. Add **GhostPoll** to your app target.

**In `Package.swift`:**

```swift
dependencies: [
    .package(url: "https://github.com/sobuu/ghostpoll-ios", from: "0.1.0")
],
targets: [
    .target(
        name: "MyApp",
        dependencies: [.product(name: "GhostPoll", package: "ghostpoll-ios")]
    )
]
```

**Minimum requirements:** iOS 16, macOS 13, Xcode 15.

### Web — JS / WASM (npm)

```bash
npm install @ghostpoll/sdk
```

The package ships an ES module bundle. Import it in your JS/TS project:

```js
import { GhostPoll } from "@ghostpoll/sdk";
```

---

## Quick start

### Android (Jetpack Compose)

**1. Initialize once** — call this from your `Application.onCreate()` or before your first
composable renders:

```kotlin
import com.ghostpoll.sdk.GhostPoll

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        GhostPoll.init(
          context = this,
            serverUrl = "https://polls.example.com",
          apiKey = "gp_your_api_key",  // from Settings → API Keys
          language = "en"                // optional — auto-detected from device locale if omitted
        )
    }
}
```

**2. Wrap your root composable** with `GhostPollHost`:

```kotlin
import com.ghostpoll.sdk.GhostPollHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GhostPollHost {
                MyAppTheme {
                    NavHost(...)
                }
            }
        }
    }
}
```

That's it. When an active poll is available and the user hasn't seen it, a dialog appears
automatically over your UI.

---

### Android (XML + Fragments)

**1. Initialize** — same as the Compose setup, in `Application.onCreate()`:

```kotlin
GhostPoll.init(
  context = this,
  serverUrl = "https://polls.example.com",
  apiKey = "gp_your_api_key"
)
```

**2. Attach to your activity:**

```kotlin
import com.ghostpoll.sdk.attach

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        GhostPoll.attach(this)   // this: FragmentActivity
    }
}
```

`attach` registers a lifecycle observer. Every time the activity resumes, it checks for an unseen
active poll and shows a `DialogFragment` if one exists.

---

### iOS (SwiftUI)

**1. Initialize** — call `initialize` before the first view renders:

```swift
import GhostPoll

@main
struct MyApp: App {
    init() {
        Task {
            await GhostPoll.shared.initialize(
                serverUrl: "https://polls.example.com",
                apiKey: "gp_your_api_key", // from Settings → API Keys
                language: "en"              // optional — auto-detected if omitted
            )
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .ghostPoll()   // magic mode: one modifier on your root view
        }
    }
}
```

The `.ghostPoll()` modifier fetches the active poll when the view appears and presents it as a
bottom sheet.

---

### iOS (UIKit)

**1. Initialize** in `AppDelegate.application(_:didFinishLaunchingWithOptions:)`:

```swift
import GhostPoll

func application(_ application: UIApplication,
                 didFinishLaunchingWithOptions launchOptions: ...) -> Bool {
    Task {
        await GhostPoll.shared.initialize(
                serverUrl: "https://polls.example.com",
                apiKey: "gp_your_api_key"
        )
    }
    return true
}
```

**2. Attach to your root view controller:**

```swift
import GhostPoll

class MainViewController: UIViewController {
    override func viewDidLoad() {
        super.viewDidLoad()
        GhostPollUIKit.attach(to: self)
    }
}
```

`attach` registers for `UIApplication.didBecomeActiveNotification`. When the app comes to the
foreground, it checks for an unseen poll and presents it as a page sheet.

---

### Compose Multiplatform (KMP)

The shared `GhostPollHost` composable works identically on all Compose Multiplatform targets
(Android, iOS via KMP, Desktop).

`GhostPoll.init` must be called **before** `GhostPollHost` enters composition. The right place
is the platform entry point, not inside a composable. Do **not** use `LaunchedEffect` for init —
it runs after composition begins, which can race with `GhostPollHost`'s internal fetch.

**Android — call the context overload in `Application.onCreate()`:**

```kotlin
// androidApp/src/main/java/…/MyApp.kt
class MyApp : Application() {
  override fun onCreate() {
    super.onCreate()
    GhostPoll.init(
      context = this,           // required on Android for SharedPreferences
      serverUrl = "https://polls.example.com",
      apiKey = "gp_your_api_key"
    )
  }
}
```

**iOS — call the common overload in `MainViewController`'s `configure` block:**

```kotlin
// iosMain/…/MainViewController.kt
fun MainViewController() = ComposeUIViewController(
  configure = {
    // runs before any composable is built
    GhostPoll.init(
      serverUrl = "https://polls.example.com",
      apiKey = "gp_your_api_key"
    )
  }
) {
  App()
}
```

**Place `GhostPollHost` on the screen where polls should appear** — this is the only change
needed in `commonMain`. Place it at the root if you want polls everywhere, or scope it to a
specific screen so polls only appear there:

```kotlin
// ✅ Polls appear only on HomeScreen (recommended if you want contextual polls)
@Composable
fun HomeScreen(onBack: () -> Unit) {
  GhostPollHost {
    // your screen content
  }
}

// ✅ Polls appear anywhere in the app (place in root composable)
@Composable
fun App() {
    GhostPollHost {
      NavHost(...) { /* all screens */ }
    }
}
```

The SDK fetches and shows the poll as soon as `GhostPollHost` enters composition. Keeping it
scoped to a screen means the poll dialog appears in context — for example, only when the user
is on the home screen — rather than immediately on every launch.

---

## Headless mode — custom UI

Use headless mode when you want to control exactly how the poll looks. The SDK fetches the data and
records submissions; you own the UI entirely.

### Android / KMP (Kotlin)

```kotlin
import com.ghostpoll.sdk.GhostPoll
import com.ghostpoll.sdk.ActivePoll

// In a ViewModel or composable with a coroutine scope:
val poll: ActivePoll? = GhostPoll.fetchActivePoll()
// Returns null if:
//   - No poll is currently active
//   - All active polls have already been seen by this user
//   - A network error occurred

if (poll != null) {
    // poll.id           — unique poll identifier
    // poll.question     — question text in the user's language
    // poll.options      — list of answer strings
    // poll.multipleChoice — true = user can pick more than one answer

    // Show your own UI, then submit:
    val selectedAnswers: List<String> = listOf("Option A")   // or multiple
    GhostPoll.submit(poll.id, selectedAnswers)
    // submit() marks the poll as seen and sends one POST per answer to the server.
    // If answers is empty, the poll is still marked as seen (user dismissed).
}
```

**Compose example:**

```kotlin
@Composable
fun MyCustomPollScreen() {
    var poll by remember { mutableStateOf<ActivePoll?>(null) }
    var selectedOptions by remember { mutableStateOf(setOf<String>()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        poll = GhostPoll.fetchActivePoll()
    }

    poll?.let { activePoll ->
        Column(modifier = Modifier.padding(16.dp)) {
            Text(activePoll.question, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))

            activePoll.options.forEach { option ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedOptions = if (activePoll.multipleChoice) {
                                if (option in selectedOptions) selectedOptions - option
                                else selectedOptions + option
                            } else {
                                setOf(option)
                            }
                        }
                        .padding(vertical = 8.dp)
                ) {
                    Checkbox(
                        checked = option in selectedOptions,
                        onCheckedChange = null   // handled by Row click
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(option)
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                enabled = selectedOptions.isNotEmpty(),
                onClick = {
                    scope.launch {
                        GhostPoll.submit(activePoll.id, selectedOptions.toList())
                        poll = null
                    }
                }
            ) {
                Text("Submit")
            }
        }
    }
}
```

### iOS (Swift)

```swift
import GhostPoll

struct MyCustomPollView: View {
    @State private var poll: ActivePoll?
    @State private var selected: Set<String> = []

    var body: some View {
        Group {
            if let poll {
                VStack(alignment: .leading, spacing: 12) {
                    Text(poll.question).font(.headline)

                    ForEach(poll.options, id: \.self) { option in
                        Button {
                            if poll.multipleChoice {
                                if selected.contains(option) { selected.remove(option) }
                                else { selected.insert(option) }
                            } else {
                                selected = [option]
                            }
                        } label: {
                            HStack {
                                Image(systemName: selected.contains(option)
                                      ? "checkmark.square.fill" : "square")
                                Text(option)
                            }
                        }
                    }

                    Button("Submit") {
                        Task {
                            try? await GhostPoll.shared.submit(
                                pollId: poll.id,
                                answers: Array(selected)
                            )
                            self.poll = nil
                        }
                    }
                    .disabled(selected.isEmpty)
                }
                .padding()
            }
        }
        .task {
            poll = await GhostPoll.shared.fetchActivePoll()
        }
    }
}
```

---

## Configuration reference

### Kotlin

```kotlin
GhostPoll.init(
    serverUrl = "https://polls.example.com",  // Required. Trailing slash is stripped automatically.
  apiKey = "gp_your_api_key",            // Required in cloud/SaaS mode (see below).
    language  = "es"                          // Optional. Auto-detected from device locale if null.
)

// Android overload (pass Context for SharedPreferences access):
GhostPoll.init(
    context   = applicationContext,
    serverUrl = "https://polls.example.com",
  apiKey = "gp_your_api_key",
    language  = null
)
```

### Swift

```swift
await GhostPoll.shared.initialize(
    serverUrl: "https://polls.example.com",  // Required.
    apiKey: "gp_your_api_key", // Required in cloud/SaaS mode (see below).
    language: "fr"                           // Optional. Auto-detected if nil.
)
```

| Parameter   | Type      | Default      | Notes                                                                                                                                                                                                                                                               |
|-------------|-----------|--------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `serverUrl` | `String`  | —            | URL of your GhostPoll server. Must be HTTPS in production.                                                                                                                                                                                                          |
| `apiKey`    | `String?` | `null`/`nil` | SDK API key from **Settings → API Keys** in your dashboard. Required in cloud/SaaS mode. Omit for self-hosted instances. If the key is wrong or missing, `fetchActivePoll()` and `submit()` throw `GhostPollUnauthorizedException` / `GhostPollError.unauthorized`. |
| `language`  | `String?` | auto-detect  | IETF tag. Falls back to `"en"` for unsupported values.                                                                                                                                                                                                              |

---

## Supported languages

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

If the device locale is not in the list above, the SDK falls back to English. If an English
translation is not available for a given poll, it uses the first available translation.

---

## How polls are shown

- The SDK only shows polls whose status is `"active"` on the server.
- Each poll is shown **at most once per device**. Seen poll IDs are persisted in platform storage (
  SharedPreferences on Android, UserDefaults on iOS, localStorage on web) and survive app restarts.
- If the user dismisses the dialog without answering, the poll is still marked as seen.
- If multiple polls are active simultaneously, only the first one (by server order) is shown per app
  session.
- Network errors are handled silently — if the server is unreachable, `fetchActivePoll()` returns
  `null` and no dialog appears.

---

## API reference

### Kotlin API

#### `GhostPoll` (object)

```kotlin
object GhostPoll {

    /**
     * Initializes the SDK. Must be called before any other method.
     * On Android, prefer the overload that takes a Context.
     *
     * @param serverUrl Base URL of your GhostPoll server.
     * @param apiKey    SDK API key from Settings → API Keys. Required in cloud/SaaS mode.
     * @param language  IETF language tag. Auto-detected from device locale when null.
     */
    fun init(serverUrl: String, apiKey: String? = null, language: String? = null)

    /**
     * Fetches the next unseen active poll for the current user.
     *
     * @return An [ActivePoll] ready to display, or null if none is available.
     * Network errors are suppressed. Throws [GhostPollUnauthorizedException] if
     * the API key is missing or invalid.
     */
    suspend fun fetchActivePoll(): ActivePoll?

    /**
     * Submits the user's answers for a poll and marks it as seen.
     * Sends one HTTP POST per answer (the server counts each option separately).
     * Passing an empty list marks the poll as seen without submitting any vote.
     *
     * @param pollId  The [ActivePoll.id] of the poll being answered.
     * @param answers The selected option strings.
     * @throws IllegalStateException if [init] has not been called.
     * @throws GhostPollUnauthorizedException if the API key is missing or invalid.
     */
    suspend fun submit(pollId: String, answers: List<String>)
}

/**
 * Thrown when the server responds with HTTP 401.
 * Indicates the API key passed to [GhostPoll.init] is missing or invalid.
 * Find your key in the GhostPoll dashboard under **Settings → API Keys**.
 */
class GhostPollUnauthorizedException(message: String) : Exception(message)
```

#### `ActivePoll` (data class)

```kotlin
data class ActivePoll(
    /** Unique poll identifier. Pass this to [GhostPoll.submit]. */
    val id: String,
    /** Poll question in the user's language. */
    val question: String,
    /** Answer options in the user's language. */
    val options: List<String>,
    /** True = user may select more than one option. */
    val multipleChoice: Boolean
)
```

#### `GhostPollHost` (composable — magic mode)

```kotlin
/**
 * Magic-mode composable for Compose Multiplatform and Jetpack Compose.
 *
 * Wrap the composable content where you want polls to appear. When an unseen active
 * poll exists, a Dialog is shown over [content] automatically.
 *
 * Placement:
 * - Wrap your root composable if you want polls to appear anywhere in the app.
 * - Wrap a specific screen composable to restrict polls to that screen only.
 *   This is useful when polls are contextually relevant to one part of the app
 *   (e.g., only on the home screen after the user is logged in).
 *
 * GhostPoll.init must be called before this composable enters composition.
 */
@Composable
fun GhostPollHost(content: @Composable () -> Unit)
```

#### Android extensions

```kotlin
// Android-specific init overload (commonMain init also works but requires
// a separately constructed Context for persistence).
fun GhostPoll.init(
  context: Context,
  serverUrl: String,
  apiKey: String? = null,
  language: String? = null
)

// Magic mode for XML/Fragment apps.
// Registers a DefaultLifecycleObserver on the activity's lifecycle.
// Shows a DialogFragment when the activity resumes and a poll is available.
fun GhostPoll.attach(activity: FragmentActivity)
```

---

### Swift API

#### `GhostPoll` (actor)

```swift
public actor GhostPoll {

    public static let shared: GhostPoll

    /// Initializes the SDK. Call this before `fetchActivePoll()` or `submit()`.
    ///
    /// - Parameters:
    ///   - serverUrl: Base URL of your GhostPoll server.
  ///   - apiKey:    SDK API key from Settings → API Keys. Required in cloud/SaaS mode.
    ///   - language:  IETF language tag. Detected from `Locale.current` when nil.
  public func initialize(serverUrl: String, apiKey: String? = nil, language: String? = nil)

    /// Fetches the next unseen active poll for the current user.
    ///
    /// - Returns: An `ActivePoll` ready to display, or nil if none is available.
  ///   Network errors are suppressed.
  /// - Throws: `GhostPollError.unauthorized` if the API key is missing or invalid.
  public func fetchActivePoll() async throws -> ActivePoll?

    /// Submits the user's answers and marks the poll as seen.
    ///
    /// - Parameters:
    ///   - pollId:  The `ActivePoll.id` being answered.
    ///   - answers: The selected option strings.
    /// - Throws: `GhostPollError.notInitialized` if `initialize` was not called.
  ///           `GhostPollError.unauthorized` if the API key is missing or invalid.
    ///           `GhostPollError.submitFailed(statusCode:)` on a server error.
    public func submit(pollId: String, answers: [String]) async throws

    /// Marks a poll as seen without submitting any answer.
    public func markAsSeen(pollId: String)
}
```

#### `ActivePoll` (struct)

```swift
public struct ActivePoll: Identifiable, Sendable {
    /// Unique poll identifier. Pass to `GhostPoll.shared.submit(pollId:answers:)`.
    public let id: String
    /// Poll question in the user's language.
    public let question: String
    /// Answer options in the user's language.
    public let options: [String]
    /// True = user may select more than one option.
    public let multipleChoice: Bool
}
```

#### `GhostPollError`

```swift
public enum GhostPollError: Error {
    /// `GhostPoll.shared.initialize` was not called before use.
    case notInitialized
  /// The server returned HTTP 401: the API key is missing or invalid.
  /// Find your key in the GhostPoll dashboard under Settings → API Keys.
  case unauthorized
    /// The server returned a non-success HTTP status code.
    case submitFailed(statusCode: Int)
}
```

#### SwiftUI magic mode

```swift
public extension View {
    /// Adds automatic poll display to any SwiftUI view.
    /// Place on your root view. Presents the poll as a bottom sheet.
    func ghostPoll() -> some View
}
```

#### UIKit magic mode

```swift
public final class GhostPollUIKit {
    /// Attaches automatic poll display to a UIViewController.
    /// Checks for a poll immediately and again every time the app becomes active.
    public static func attach(to viewController: UIViewController)
}
```
