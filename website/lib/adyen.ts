import { Client, CheckoutAPI, hmacValidator } from "@adyen/api-library"

const client = new Client({
  apiKey: process.env.ADYEN_API_KEY!,
  environment: (process.env.ADYEN_ENVIRONMENT ?? "TEST") === "live" ? "LIVE" : "TEST",
})

export const checkout = new CheckoutAPI(client)
export const validator = new hmacValidator()

export const MERCHANT_ACCOUNT = process.env.ADYEN_MERCHANT_ACCOUNT!
