import type { ChatThreadRow, SellerOrder } from "./api";

/** null = no endpoint yet (shown as unavailable, never as 0). */
export type TodayCounts = {
  newOrders: number;
  shipDeadline: number;
  trackingMissing: number;
  chats: number;
  claims: number;
  cancelRequests: number;
  deletedProducts: number;
};

export type TodayInputs = { claims: number; chats: number; deletedProducts: number; cancelRequests: number };

export const DEADLINE_WINDOW_MS = 24 * 60 * 60 * 1000;

/** Paid or preparing and not yet shipped: still owes the seller an action. */
export const isUnshipped = (order: SellerOrder): boolean =>
  order.shipment === null && (order.status === "PAID" || order.status === "PREPARING");

/** Due within 24 hours, or already past due. */
export const isDueSoon = (order: SellerOrder, nowMs: number): boolean =>
  isUnshipped(order) && order.shipDeadlineAt !== null && Date.parse(order.shipDeadlineAt) - nowMs <= DEADLINE_WINDOW_MS;

/** Unshipped groups soonest deadline first; the home screen shows the head of this list. */
export const deadlineOrders = (orders: readonly SellerOrder[], limit: number): SellerOrder[] =>
  orders
    .filter((o) => isUnshipped(o) && o.shipDeadlineAt !== null)
    .sort((a, b) => Date.parse(a.shipDeadlineAt ?? "") - Date.parse(b.shipDeadlineAt ?? ""))
    .slice(0, limit);

/** A thread is awaiting the seller's reply while it has unread buyer messages. */
export const countChatsAwaitingReply = (threads: readonly ChatThreadRow[]): number =>
  threads.filter((t) => t.unreadCount > 0).length;

/** Derives the seven number cards from the order list plus the other counted lists. */
export function countToday(orders: readonly SellerOrder[], inputs: TodayInputs, nowMs: number): TodayCounts {
  return {
    newOrders: orders.filter((o) => o.status === "PAID").length,
    shipDeadline: orders.filter((o) => isDueSoon(o, nowMs)).length,
    trackingMissing: orders.filter((o) => o.status === "PREPARING" && o.shipment === null).length,
    chats: inputs.chats,
    claims: inputs.claims,
    cancelRequests: inputs.cancelRequests,
    deletedProducts: inputs.deletedProducts,
  };
}
