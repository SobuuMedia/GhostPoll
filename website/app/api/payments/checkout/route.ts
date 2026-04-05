import { NextResponse } from "next/server"
import { auth } from "@/lib/auth"
import { checkout, MERCHANT_ACCOUNT } from "@/lib/adyen"
import { prisma } from "@/lib/prisma"

export async function POST() {
  const session = await auth()
  if (!session?.user?.id) {
    return NextResponse.json({ error: "Unauthorized" }, { status: 401 })
  }

  const userId = session.user.id

  // Check for existing active subscription
  const existing = await prisma.subscription.findUnique({ where: { userId } })
  if (existing?.status === "active") {
    return NextResponse.json({ error: "Already subscribed" }, { status: 409 })
  }

  const returnUrl = `${process.env.NEXTAUTH_URL}/dashboard?adyen=return`

  const response = await checkout.PaymentsApi.sessions({
    merchantAccount: MERCHANT_ACCOUNT,
    amount: { currency: "EUR", value: 900 }, // €9.00
    reference: `ghostpoll-sub-${userId}-${Date.now()}`,
    returnUrl,
    shopperReference: userId,
    recurringProcessingModel: "Subscription",
    storePaymentMethodMode: "askForConsent",
    shopperInteraction: "Ecommerce",
    channel: "Web",
    metadata: {
      userId,
      planId: "cloud",
    },
  })

  return NextResponse.json({
    sessionId: response.id,
    sessionData: response.sessionData,
    clientKey: process.env.ADYEN_CLIENT_KEY,
    environment: process.env.ADYEN_ENVIRONMENT ?? "test",
  })
}
