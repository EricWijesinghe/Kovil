import type { OrderSummary } from "../api/commerceTypes";
import type { WithdrawalReason } from "./privacyApi";

/** Orders that still block account deletion. Mirrors DeletionBlockerRepository on the server. */
export const OPEN_ORDER_STATUSES: readonly string[] = ["PAID", "PREPARING", "SHIPPED", "DELIVERED"];

export const WITHDRAWAL_REASONS: readonly WithdrawalReason[] = ["NOT_USING", "LEAVING_KOREA", "DELIVERY_PROBLEM", "OTHER"];

/** Orders from one page that are still open. Used to name the blocking orders on the C-74 screen. */
export function inProgressOrders(items: readonly OrderSummary[]): OrderSummary[] {
  return items.filter((o) => OPEN_ORDER_STATUSES.includes(o.status));
}
