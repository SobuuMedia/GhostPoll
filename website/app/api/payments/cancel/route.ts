import { NextResponse } from "next/server"
import { auth } from "@/lib/auth"
import { prisma } from "@/lib/prisma"

export async function POST() {
  const session = await auth()
  if (!session?.user?.id) {
    return NextResponse.json({ error: "Unauthorized" }, { status: 401 })
  }

  const userId = session.user.id

  const subscription = await prisma.subscription.findUnique({ where: { userId } })
  if (!subscription) {
    return NextResponse.json({ error: "No subscription found" }, { status: 404 })
  }
  if (subscription.status === "canceled") {
    return NextResponse.json({ error: "Already canceled" }, { status: 409 })
  }

  // Mark as canceled — access remains until currentPeriodEnd
  await prisma.subscription.update({
    where: { userId },
    data: { status: "canceled" },
  })

  return NextResponse.json({ success: true, accessUntil: subscription.currentPeriodEnd })
}
