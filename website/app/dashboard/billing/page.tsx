import { auth } from "@/lib/auth"
import { prisma } from "@/lib/prisma"
import { BillingClient } from "./billing-client"

export default async function BillingPage() {
  const session = await auth()
  const userId = session!.user!.id!

  const subscription = await prisma.subscription.findUnique({ where: { userId } })

  return (
    <div className="max-w-xl">
      <h1 className="text-2xl font-bold mb-8">Billing</h1>
      <BillingClient subscription={subscription} />
    </div>
  )
}
