import type { AdminOrderDetail } from "../api/types";

export type TimelineStep = "CREATED" | "PAID" | "CANCELLED" | "PAYMENT_CANCELED";

/**
 * Status history rebuilt from the timestamps the order carries (no history table yet).
 * Steps without a timestamp are omitted; the result is oldest first and never mutates the input.
 */
export const orderTimeline = (order: AdminOrderDetail): { step: TimelineStep; at: string }[] => {
  const steps: { step: TimelineStep; at: string | null }[] = [
    { step: "CREATED", at: order.createdAt },
    { step: "PAID", at: order.paidAt },
    { step: "CANCELLED", at: order.cancelledAt },
    { step: "PAYMENT_CANCELED", at: order.paymentCanceledAt },
  ];
  return steps
    .filter((s): s is { step: TimelineStep; at: string } => s.at !== null)
    .sort((a, b) => Date.parse(a.at) - Date.parse(b.at));
};

/** Refund status label key: nothing refunded, partly refunded, or fully refunded. */
export const refundState = (order: AdminOrderDetail): "NONE" | "PARTIAL" | "FULL" => {
  if (order.refundedKrw <= 0) return "NONE";
  return order.refundedKrw >= order.totalKrw ? "FULL" : "PARTIAL";
};
