import Link from "next/link"

export default function LandingPage() {
  return (
    <>
      {/* Hero */}
      <section className="py-24 px-4 sm:px-6 text-center">
        <div className="max-w-3xl mx-auto">
          <div className="inline-flex items-center gap-2 bg-gray-100 dark:bg-gray-800 text-gray-600 dark:text-gray-400 text-sm px-3 py-1 rounded-full mb-6">
            <span className="w-2 h-2 bg-green-500 rounded-full" />
            Open source · Self-hostable · Privacy-first
          </div>
          <h1 className="text-5xl sm:text-6xl font-bold tracking-tight mb-6 leading-tight">
            In-app polls that
            <br />
            <span className="text-gray-500">respect your users</span>
          </h1>
          <p className="text-xl text-gray-600 dark:text-gray-400 mb-10 max-w-2xl mx-auto">
            Add a poll to your Android, iOS, or web app in one line of code. Only answers are collected —
            no cookies, no device IDs, no PII. Ever.
          </p>
          <div className="flex flex-col sm:flex-row items-center justify-center gap-4">
            <Link
              href="/sign-up"
              className="bg-gray-900 dark:bg-white text-white dark:text-gray-900 px-8 py-3 rounded-xl font-semibold text-lg hover:opacity-90 transition-opacity"
            >
              Start for free
            </Link>
            <Link
              href="/docs/self-hosting"
              className="text-gray-600 dark:text-gray-400 px-8 py-3 rounded-xl font-semibold text-lg border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800 transition-colors"
            >
              Self-host with Docker
            </Link>
          </div>
        </div>
      </section>

      {/* Code snippet */}
      <section className="py-12 px-4 sm:px-6">
        <div className="max-w-3xl mx-auto">
          <div className="bg-gray-950 rounded-2xl p-6 text-sm font-mono overflow-x-auto">
            <div className="flex gap-1 mb-4">
              <span className="w-3 h-3 rounded-full bg-red-500" />
              <span className="w-3 h-3 rounded-full bg-yellow-500" />
              <span className="w-3 h-3 rounded-full bg-green-500" />
            </div>
            <pre className="text-gray-300 leading-relaxed">
{`// Android
<span class="text-blue-400">GhostPollHost</span>() // That's it.

// iOS
<span class="text-blue-400">YourView</span>()
    .<span class="text-purple-400">ghostPoll</span>()

// Web
<span class="text-yellow-400">GhostPoll</span>.<span class="text-blue-400">mount</span>(<span class="text-green-400">"#container"</span>)`}
            </pre>
          </div>
        </div>
      </section>

      {/* Features */}
      <section className="py-20 px-4 sm:px-6">
        <div className="max-w-6xl mx-auto">
          <h2 className="text-3xl font-bold text-center mb-14">Everything you need</h2>
          <div className="grid md:grid-cols-3 gap-8">
            {[
              {
                title: "Multi-platform SDK",
                description:
                  "One SDK for Android, iOS, Web, and Desktop. Kotlin Multiplatform + native Swift. Magic mode shows polls automatically.",
              },
              {
                title: "Admin dashboard",
                description:
                  "Web-based dashboard to create polls, add translations in 10+ languages, schedule releases, and view results.",
              },
              {
                title: "Self-hostable",
                description:
                  "One Docker command. SQLite by default, PostgreSQL for scale. MIT licensed — your data stays yours.",
              },
              {
                title: "Privacy by design",
                description:
                  "No user accounts, no session tracking, no fingerprinting. Responses are plain text answers, nothing more.",
              },
              {
                title: "Secure out of the box",
                description:
                  "Rate limiting, CORS, security headers, input validation, and bearer token auth — all enabled by default.",
              },
              {
                title: "94 automated tests",
                description:
                  "54 server integration tests + 40 ViewModel tests. Merge with confidence.",
              },
            ].map((f) => (
              <div key={f.title} className="p-6 rounded-2xl border border-gray-200 dark:border-gray-800">
                <h3 className="font-semibold text-lg mb-2">{f.title}</h3>
                <p className="text-gray-600 dark:text-gray-400 text-sm leading-relaxed">{f.description}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="py-24 px-4 sm:px-6 text-center">
        <div className="max-w-xl mx-auto">
          <h2 className="text-3xl font-bold mb-4">Ready to add your first poll?</h2>
          <p className="text-gray-600 dark:text-gray-400 mb-8">
            Hosted cloud or self-hosted — both free to start.
          </p>
          <div className="flex flex-col sm:flex-row items-center justify-center gap-4">
            <Link
              href="/sign-up"
              className="bg-gray-900 dark:bg-white text-white dark:text-gray-900 px-8 py-3 rounded-xl font-semibold hover:opacity-90 transition-opacity"
            >
              Create an account
            </Link>
            <Link
              href="/docs"
              className="text-gray-600 dark:text-gray-400 px-8 py-3 rounded-xl font-semibold border border-gray-200 dark:border-gray-700 hover:bg-gray-50 dark:hover:bg-gray-800 transition-colors"
            >
              Read the docs
            </Link>
          </div>
        </div>
      </section>
    </>
  )
}
