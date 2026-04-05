import Link from "next/link"

export const metadata = { title: "Docs — GhostPoll" }

export default function DocsIndex() {
  return (
    <div>
      <h1>GhostPoll Documentation</h1>
      <p>
        GhostPoll is a privacy-first polls platform with a Ktor backend, a Compose Multiplatform admin
        dashboard, and SDKs for Android, iOS, and Web.
      </p>

      <h2>Where to start</h2>
      <ul>
        <li>
          <Link href="/docs/self-hosting">Self-hosting with Docker</Link> — run GhostPoll on your own
          server in minutes
        </li>
        <li>
          <Link href="/docs/android-sdk">Android / KMP SDK</Link> — integrate polls into your Android
          or multiplatform app
        </li>
        <li>
          <Link href="/docs/ios-sdk">iOS SDK</Link> — native Swift Package Manager integration
        </li>
        <li>
          <Link href="/docs/js-sdk">JavaScript SDK</Link> — add polls to any web app
        </li>
        <li>
          <Link href="/docs/api-reference">REST API reference</Link> — all endpoints and request/response
          shapes
        </li>
      </ul>

      <h2>Architecture overview</h2>
      <p>
        The GhostPoll backend is a Ktor HTTP server that stores polls in SQLite (default) or PostgreSQL.
        The admin dashboard is a Compose Multiplatform WebAssembly app served by nginx. Both run as
        Docker containers.
      </p>
      <p>
        Your app integrates the GhostPoll SDK, which automatically detects the device language and fetches
        the matching poll from your server. Responses are submitted anonymously — no user identifier is ever
        sent.
      </p>
    </div>
  )
}
