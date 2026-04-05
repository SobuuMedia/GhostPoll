"use client"

import { signIn } from "next-auth/react"
import { useSearchParams } from "next/navigation"
import Link from "next/link"
import { useState } from "react"

export default function SignInPage() {
  const params = useSearchParams()
  const verify = params.get("verify") === "1"
  const [email, setEmail] = useState("")
  const [submitted, setSubmitted] = useState(false)
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    setLoading(true)
    await signIn("nodemailer", { email, callbackUrl: "/dashboard", redirect: false })
    setSubmitted(true)
    setLoading(false)
  }

  return (
    <div className="min-h-screen flex items-center justify-center px-4">
      <div className="w-full max-w-sm">
        <Link href="/" className="block text-center font-bold text-2xl mb-8">
          GhostPoll
        </Link>

        {submitted || verify ? (
          <div className="text-center">
            <div className="text-4xl mb-4">📬</div>
            <h1 className="text-xl font-semibold mb-2">Check your email</h1>
            <p className="text-gray-600 dark:text-gray-400 text-sm">
              We sent a magic link to <strong>{email || "your email"}</strong>. Click it to sign in.
            </p>
          </div>
        ) : (
          <>
            <h1 className="text-2xl font-bold text-center mb-2">Sign in</h1>
            <p className="text-gray-500 text-center text-sm mb-8">
              We&apos;ll send a magic link to your email.
            </p>
            <form onSubmit={handleSubmit} className="flex flex-col gap-4">
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                required
                className="w-full border border-gray-300 dark:border-gray-700 rounded-xl px-4 py-3 text-sm bg-transparent focus:outline-none focus:ring-2 focus:ring-gray-900 dark:focus:ring-white"
              />
              <button
                type="submit"
                disabled={loading}
                className="w-full bg-gray-900 dark:bg-white text-white dark:text-gray-900 py-3 rounded-xl font-semibold text-sm hover:opacity-90 transition-opacity disabled:opacity-50"
              >
                {loading ? "Sending…" : "Send magic link"}
              </button>
            </form>
            <p className="text-center text-sm text-gray-500 mt-6">
              No account yet?{" "}
              <Link href="/sign-up" className="underline hover:text-gray-900 dark:hover:text-gray-100">
                Sign up
              </Link>
            </p>
          </>
        )}
      </div>
    </div>
  )
}
