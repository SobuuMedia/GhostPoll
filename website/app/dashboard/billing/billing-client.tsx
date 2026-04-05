"use client"

import { useState } from "react"

interface Subscription {
  status: string
  planId: string
  currentPeriodEnd: Date
}

export function BillingClient({ subscription }: { subscription: Subscription | null }) {
  const [canceling, setCanceling] = useState(false)
  const [cancelDone, setCancelDone] = useState(false)
  const [subscribing, setSubscribing] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const isActive = subscription?.status === "active" || subscription?.status === "trialing"
  const isCanceled = subscription?.status === "canceled"

  async function handleSubscribe() {
    setSubscribing(true)
    setError(null)
    try {
      const res = await fetch("/api/payments/checkout", { method: "POST" })
      const data = await res.json()
      if (!res.ok) throw new Error(data.error ?? "Failed to create checkout session")

      // Dynamically load Adyen Drop-in (CDN) to avoid SSR issues
      const { AdyenCheckout } = await import("@adyen/adyen-web")

      const adyenCheckout = await AdyenCheckout({
        environment: data.environment,
        clientKey: data.clientKey,
        session: { id: data.sessionId, sessionData: data.sessionData },
        onPaymentCompleted: () => {
          window.location.href = "/dashboard?subscribed=1"
        },
        onError: (err: Error) => {
          setError(err.message)
          setSubscribing(false)
        },
      })

      adyenCheckout.create("dropin").mount("#adyen-dropin")
    } catch (e) {
      setError(e instanceof Error ? e.message : "Something went wrong")
      setSubscribing(false)
    }
  }

  async function handleCancel() {
    if (!confirm("Cancel your subscription? You'll keep access until the end of the billing period.")) return
    setCanceling(true)
    const res = await fetch("/api/payments/cancel", { method: "POST" })
    if (res.ok) setCancelDone(true)
    else setError("Failed to cancel subscription")
    setCanceling(false)
  }

  if (!subscription || (!isActive && !isCanceled)) {
    return (
      <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-8">
        <h2 className="font-semibold mb-2">No active subscription</h2>
        <p className="text-gray-600 dark:text-gray-400 text-sm mb-6">
          Subscribe to the Cloud plan (€9/month) to get your hosted API key.
        </p>

        {subscribing ? (
          <div id="adyen-dropin" className="min-h-24" />
        ) : (
          <button
            onClick={handleSubscribe}
            className="bg-gray-900 dark:bg-white text-white dark:text-gray-900 px-6 py-3 rounded-xl font-semibold text-sm hover:opacity-90 transition-opacity"
          >
            Subscribe — €9/month
          </button>
        )}

        {error && <p className="text-red-600 text-sm mt-3">{error}</p>}
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-6">
        <h2 className="text-sm font-medium text-gray-500 mb-4">Current plan</h2>
        <div className="flex items-center justify-between mb-1">
          <span className="font-semibold capitalize">{subscription.planId} plan</span>
          <span
            className={`text-xs px-2 py-1 rounded-full ${
              isCanceled || cancelDone
                ? "bg-red-100 text-red-700 dark:bg-red-900 dark:text-red-300"
                : "bg-green-100 text-green-700 dark:bg-green-900 dark:text-green-300"
            }`}
          >
            {cancelDone ? "canceled" : subscription.status}
          </span>
        </div>
        <p className="text-sm text-gray-500">
          {isCanceled || cancelDone
            ? `Access until ${new Date(subscription.currentPeriodEnd).toLocaleDateString("en-GB")}`
            : `Renews ${new Date(subscription.currentPeriodEnd).toLocaleDateString("en-GB")}`}
        </p>
      </div>

      {!isCanceled && !cancelDone && (
        <div className="border border-gray-200 dark:border-gray-800 rounded-2xl p-6">
          <h2 className="text-sm font-medium text-gray-500 mb-4">Danger zone</h2>
          <button
            onClick={handleCancel}
            disabled={canceling}
            className="text-red-600 border border-red-200 px-4 py-2 rounded-lg text-sm hover:bg-red-50 dark:hover:bg-red-900/20 transition-colors disabled:opacity-50"
          >
            {canceling ? "Canceling…" : "Cancel subscription"}
          </button>
          {error && <p className="text-red-600 text-sm mt-3">{error}</p>}
        </div>
      )}
    </div>
  )
}
