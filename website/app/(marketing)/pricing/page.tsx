import Link from "next/link"

export const metadata = {
  title: "Pricing — GhostPoll",
}

const plans = [
  {
    name: "Self-hosted",
    price: "Free",
    description: "Run GhostPoll on your own infrastructure. MIT licensed.",
    cta: "Read the docs",
    href: "/docs/self-hosting",
    features: [
      "Unlimited polls",
      "Unlimited responses",
      "All SDK platforms (Android, iOS, Web)",
      "Docker one-command setup",
      "SQLite or PostgreSQL",
      "Community support (GitHub Issues)",
    ],
    highlight: false,
  },
  {
    name: "Cloud",
    price: "€9",
    period: "/month",
    description: "Managed hosting. No servers to run — just integrate the SDK.",
    cta: "Get started",
    href: "/sign-up",
    features: [
      "Everything in Self-hosted",
      "Managed server infrastructure",
      "Automatic backups",
      "Uptime monitoring",
      "API key + endpoint, ready in seconds",
      "Email support",
    ],
    highlight: true,
  },
]

export default function PricingPage() {
  return (
    <section className="py-24 px-4 sm:px-6">
      <div className="max-w-4xl mx-auto text-center mb-16">
        <h1 className="text-4xl sm:text-5xl font-bold mb-4">Simple, honest pricing</h1>
        <p className="text-xl text-gray-600 dark:text-gray-400">
          Open source and free forever. Pay only if you want us to run it for you.
        </p>
      </div>

      <div className="max-w-4xl mx-auto grid md:grid-cols-2 gap-8">
        {plans.map((plan) => (
          <div
            key={plan.name}
            className={`rounded-2xl p-8 flex flex-col gap-6 ${
              plan.highlight
                ? "bg-gray-900 dark:bg-white text-white dark:text-gray-900 shadow-xl"
                : "border border-gray-200 dark:border-gray-800"
            }`}
          >
            <div>
              <p
                className={`text-sm font-medium mb-1 ${
                  plan.highlight ? "text-gray-400 dark:text-gray-500" : "text-gray-500"
                }`}
              >
                {plan.name}
              </p>
              <div className="flex items-baseline gap-1">
                <span className="text-4xl font-bold">{plan.price}</span>
                {plan.period && (
                  <span className={plan.highlight ? "text-gray-400 dark:text-gray-500" : "text-gray-500"}>
                    {plan.period}
                  </span>
                )}
              </div>
              <p
                className={`mt-2 text-sm ${
                  plan.highlight ? "text-gray-400 dark:text-gray-500" : "text-gray-600 dark:text-gray-400"
                }`}
              >
                {plan.description}
              </p>
            </div>

            <ul className="flex flex-col gap-3 flex-1">
              {plan.features.map((f) => (
                <li key={f} className="flex items-start gap-2 text-sm">
                  <span
                    className={`mt-0.5 ${plan.highlight ? "text-green-400 dark:text-green-600" : "text-green-600"}`}
                  >
                    ✓
                  </span>
                  <span className={plan.highlight ? "text-gray-200 dark:text-gray-700" : ""}>{f}</span>
                </li>
              ))}
            </ul>

            <Link
              href={plan.href}
              className={`text-center py-3 rounded-xl font-semibold text-sm transition-opacity hover:opacity-90 ${
                plan.highlight
                  ? "bg-white dark:bg-gray-900 text-gray-900 dark:text-white"
                  : "bg-gray-900 dark:bg-white text-white dark:text-gray-900"
              }`}
            >
              {plan.cta}
            </Link>
          </div>
        ))}
      </div>

      <p className="text-center text-sm text-gray-500 mt-12">
        Payments processed by{" "}
        <a href="https://adyen.com" target="_blank" rel="noopener noreferrer" className="underline">
          Adyen
        </a>
        . Cancel anytime.
      </p>
    </section>
  )
}
