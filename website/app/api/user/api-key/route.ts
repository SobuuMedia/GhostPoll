import { NextResponse } from "next/server"
import { auth } from "@/lib/auth"
import { prisma } from "@/lib/prisma"
import { randomUUID } from "crypto"

export async function POST() {
  const session = await auth()
  if (!session?.user?.id) {
    return NextResponse.json({ error: "Unauthorized" }, { status: 401 })
  }

  const userId = session.user.id

  const subscription = await prisma.subscription.findUnique({ where: { userId } })
  if (!subscription || subscription.status === "canceled") {
    return NextResponse.json({ error: "No active subscription" }, { status: 403 })
  }

  const project = await prisma.project.update({
    where: { userId },
    data: { apiKey: randomUUID() },
  })

  return NextResponse.json({ apiKey: project.apiKey })
}
