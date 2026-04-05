import { auth } from "@/lib/auth"
import { prisma } from "@/lib/prisma"
import { CopyButton } from "@/components/copy-button"
import Link from "next/link"

async function getProject(userId: string) {
  return prisma.project.findUnique({ where: { userId } })
}

async function getSubscription(userId: string) {
  return prisma.subscription.findUnique({ where: { userId } })
}

export default async function DashboardPage() {
  const session = await auth()
  const userId = session!.user!.id!

  const [project, subscription] = await Promise.all([
    getProject(userId),
    getSubscription(userId),
  ])

  const isActive = subscription?.status === "active" || subscription?.status === "trialing"

  return (
    <div className="max-w-2xl">
      <h1 className="text-2xl font-bold mb-8">Overview</h1>

      {!isActive ? (
        <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-8 text-center">
          <h2 className="text-lg font-semibold mb-2">No active subscription</h2>
          <p className="text-gray-600 dark:text-gray-400 text-sm mb-6">
            Subscribe to get your API key and hosted server endpoint.
          </p>
          <Link
            href="/pricing"
            className="inline-block bg-gray-900 dark:bg-white text-white dark:text-gray-900 px-6 py-3 rounded-xl font-semibold text-sm hover:opacity-90 transition-opacity"
          >
            View plans
          </Link>
        </div>
      ) : (
        <div className="flex flex-col gap-6">
          {/* API Key */}
          <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-6">
            <h2 className="text-sm font-medium text-gray-500 mb-1">API Key</h2>
            <div className="flex items-center gap-3 mt-2">
              <code className="flex-1 bg-gray-100 dark:bg-gray-800 px-4 py-2 rounded-lg text-sm font-mono break-all">
                {project?.apiKey ?? "—"}
              </code>
              <CopyButton text={project?.apiKey ?? ""} />
            </div>
          </div>

          {/* Server URL */}
          <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-6">
            <h2 className="text-sm font-medium text-gray-500 mb-1">Server URL</h2>
            <div className="flex items-center gap-3 mt-2">
              <code className="flex-1 bg-gray-100 dark:bg-gray-800 px-4 py-2 rounded-lg text-sm font-mono">
                {process.env.GHOSTPOLL_SERVER_URL ?? "https://api.ghostpoll.dev"}
              </code>
              <CopyButton text={process.env.GHOSTPOLL_SERVER_URL ?? "https://api.ghostpoll.dev"} />
            </div>
            <p className="text-xs text-gray-500 mt-2">
              Pass this URL to{" "}
              <code className="font-mono">GhostPoll.init(serverUrl = &quot;...&quot;)</code> in your SDK setup.
            </p>
          </div>

          {/* Subscription status */}
          <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-6">
            <h2 className="text-sm font-medium text-gray-500 mb-3">Subscription</h2>
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <span className="w-2 h-2 rounded-full bg-green-500" />
                <span className="text-sm capitalize">{subscription?.status}</span>
                <span className="text-sm text-gray-500">· {subscription?.planId} plan</span>
              </div>
              <Link
                href="/dashboard/billing"
                className="text-sm text-gray-500 underline hover:text-gray-900 dark:hover:text-gray-100"
              >
                Manage
              </Link>
            </div>
          </div>

          {/* Quick start */}
          <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-6">
            <h2 className="text-sm font-medium text-gray-500 mb-3">Quick start</h2>
            <div className="flex flex-col gap-2 text-sm">
              <Link href="/docs/android-sdk" className="text-blue-600 dark:text-blue-400 hover:underline">
                Android / Kotlin Multiplatform SDK →
              </Link>
              <Link href="/docs/ios-sdk" className="text-blue-600 dark:text-blue-400 hover:underline">
                iOS (Swift) SDK →
              </Link>
              <Link href="/docs/js-sdk" className="text-blue-600 dark:text-blue-400 hover:underline">
                JavaScript / Web SDK →
              </Link>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}

