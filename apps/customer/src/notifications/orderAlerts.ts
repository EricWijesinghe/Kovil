import type { CursorPage } from "../api/commerceTypes";

/** First order = the member's only order so far: one item and no further page. */
export function isFirstOrder(page: CursorPage<unknown>): boolean {
  return page.items.length === 1 && page.nextCursor === null;
}

/** Offer the order-alert card after the first order unless the OS already grants notifications. */
export function shouldOfferOrderAlerts(firstOrder: boolean, permission: string): boolean {
  return firstOrder && permission !== "granted";
}
