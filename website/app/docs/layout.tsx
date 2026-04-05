import Link from "next/link"

const nav = [
  {
    section: "Getting started",
    links: [
      { href: "/docs", label: "Introduction" },
      { href: "/docs/self-hosting", label: "Self-hosting (Docker)" },
    ],
  },
  {
    section: "SDK",
    links: [
      { href: "/docs/android-sdk", label: "Android / KMP" },
      { href: "/docs/ios-sdk", label: "iOS (Swift)" },
      { href: "/docs/js-sdk", label: "JavaScript / Web" },
    ],
  },
  {
    section: "Reference",
    links: [{ href: "/docs/api-reference", label: "REST API" }],
  },
]

export default function DocsLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-12 flex gap-12">
      {/* Sidebar */}
      <aside className="hidden md:block w-52 shrink-0">
        <Link href="/" className="block font-bold text-lg mb-8">
          GhostPoll
        </Link>
        <nav className="flex flex-col gap-6">
          {nav.map((group) => (
            <div key={group.section}>
              <p className="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-2">
                {group.section}
              </p>
              <ul className="flex flex-col gap-1">
                {group.links.map((link) => (
                  <li key={link.href}>
                    <Link
                      href={link.href}
                      className="text-sm text-gray-600 dark:text-gray-400 hover:text-gray-900 dark:hover:text-gray-100 transition-colors block py-0.5"
                    >
                      {link.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>
      </aside>

      {/* Content */}
      <article className="flex-1 prose dark:prose-invert max-w-none">{children}</article>
    </div>
  )
}
