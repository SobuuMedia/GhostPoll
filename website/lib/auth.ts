import NextAuth from "next-auth"
import { PrismaAdapter } from "@auth/prisma-adapter"
import Nodemailer from "next-auth/providers/nodemailer"
import { prisma } from "@/lib/prisma"

// In development, when SMTP env vars are absent, print the magic link to the
// terminal instead of sending an email. This lets you test auth locally with
// zero external services.
const devTransport =
  process.env.NODE_ENV === "development" && !process.env.BREVO_SMTP_USER
    ? {
        sendMail: (opts: { to: string; subject: string; text: string }) => {
          console.log("\n─────────────────────────────────────────")
          console.log("📬  Magic link for:", opts.to)
          const match = opts.text.match(/https?:\/\/\S+/)
          console.log("🔗 ", match?.[0] ?? opts.text)
          console.log("─────────────────────────────────────────\n")
        },
      }
    : {
        host: process.env.BREVO_SMTP_HOST,
        port: Number(process.env.BREVO_SMTP_PORT ?? 587),
        auth: {
          user: process.env.BREVO_SMTP_USER,
          pass: process.env.BREVO_SMTP_PASS,
        },
      }

export const { handlers, auth, signIn, signOut } = NextAuth({
  adapter: PrismaAdapter(prisma),
  providers: [
    Nodemailer({
      server: devTransport,
      from: process.env.EMAIL_FROM ?? "noreply@ghostpoll.dev",
    }),
  ],
  pages: {
    signIn: "/sign-in",
    verifyRequest: "/sign-in?verify=1",
    error: "/sign-in",
  },
  callbacks: {
    session({ session, user }) {
      session.user.id = user.id
      return session
    },
  },
})
