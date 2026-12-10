/** Message keys for a failed pay tap. A dormant Toss is a setup state, not a crash or a generic error. */
export type CheckoutErrorKey = "order.nativePaymentPending" | "order.paymentsSettingUp" | "order.unpaidLimit" | "order.checkoutError";

/** PAYMENTS_NOT_CONFIGURED is the 503 from POST /v1/orders (no order written); TOSS_CLIENT_KEY_MISSING is the client-side guard. */
export function checkoutErrorKey(e: unknown): CheckoutErrorKey {
  if (e instanceof Error && e.message === "NATIVE_UNSUPPORTED") return "order.nativePaymentPending";
  const code = (e as { code?: unknown } | null | undefined)?.code;
  if (code === "PAYMENTS_NOT_CONFIGURED" || (e instanceof Error && e.message === "TOSS_CLIENT_KEY_MISSING")) {
    return "order.paymentsSettingUp";
  }
  // 409 when the buyer already has the maximum number of unpaid orders (orders.maxOpenPerUser).
  if (code === "UNPAID_ORDER_LIMIT") return "order.unpaidLimit";
  return "order.checkoutError";
}
