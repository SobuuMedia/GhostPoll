import { NextRequest, NextResponse } from "next/server"
import { validator } from "@/lib/adyen"
import { prisma } from "@/lib/prisma"

const HMAC_KEY = process.env.ADYEN_WEBHOOK_HMAC_KEY!

export async function POST(req: NextRequest) {
  const body = await req.json()

  const notificationItems: AdyenNotificationItem[] = body.notificationItems ?? []

  for (const item of notificationItems) {
    const notification = item.NotificationRequestItem

    // Verify HMAC signature
    if (!validator.validateHMAC(notification, HMAC_KEY)) {
      return NextResponse.json({ error: "Invalid HMAC" }, { status: 401 })
    }

    const eventCode = notification.eventCode
    const userId = notification.additionalData?.["metadata.userId"] as string | undefined
    const recurringRef = notification.additionalData?.["recurring.recurringDetailReference"] as string | undefined
    const merchantReference = notification.merchantReference

    if (!userId) continue

    // Validate merchantReference format and consistency with metadata userId
    if (
      !merchantReference ||
      !merchantReference.startsWith(`ghostpoll-sub-${userId}-`)
    ) {
      return NextResponse.json({ error: "Invalid merchant reference" }, { status: 400 })
    }

    switch (eventCode) {
      case "AUTHORISATION":
        if (notification.success === "true") {
          // Create or reactivate subscription + project
          await prisma.$transaction(async (tx) => {
            await tx.subscription.upsert({
              where: { userId },
              create: {
                userId,
                adyenRecurringRef: recurringRef ?? null,
                status: "active",
                planId: "cloud",
                currentPeriodEnd: nextMonthFromNow(),
              },
              update: {
                status: "active",
                adyenRecurringRef: recurringRef ?? undefined,
                currentPeriodEnd: nextMonthFromNow(),
              },
            })

            // Create project (API key) if it doesn't exist yet
            await tx.project.upsert({
              where: { userId },
              create: { userId },
              update: {},
            })
          })
        }
        break

      case "RECURRING_CONTRACT":
        if (recurringRef) {
          await prisma.subscription.updateMany({
            where: { userId },
            data: { adyenRecurringRef: recurringRef },
          })
        }
        break

      case "CANCELLATION":
      case "CANCEL_OR_REFUND":
        await prisma.subscription.updateMany({
          where: { userId },
          data: { status: "canceled" },
        })
        break

      case "RECURRING_CHARGE":
        if (notification.success === "true") {
          await prisma.subscription.updateMany({
            where: { userId },
            data: {
              status: "active",
              currentPeriodEnd: nextMonthFromNow(),
            },
          })
        } else {
          await prisma.subscription.updateMany({
            where: { userId },
            data: { status: "past_due" },
          })
        }
        break
    }
  }

  // Adyen requires this exact response to acknowledge receipt
  return NextResponse.json({ notificationResponse: "[accepted]" })
}

function nextMonthFromNow(): Date {
  const d = new Date()
  d.setMonth(d.getMonth() + 1)
  return d
}

interface AdyenNotificationItem {
  NotificationRequestItem: {
    eventCode: string
    success: string
    merchantReference: string
    additionalData?: Record<string, string>
  }
}
