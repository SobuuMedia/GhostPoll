import type { Metadata } from "next"
import "./globals.css"

export const metadata: Metadata = {
  title: "GhostPoll — Privacy-first in-app polls",
  description:
    "Add anonymous polls to your Android, iOS, or web app in one line of code. No user data collected — only answers.",
}

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  )
}
