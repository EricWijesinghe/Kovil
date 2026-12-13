/** Orders that never got paid do not count toward "first order". */
const NOT_PLACED = new Set(["CREATED", "FAILED"]);

interface OrderPage {
  items: readonly { id: string; status: string }[];
  nextCursor: string | null;
}

/** First order = the just-placed order is the member's only placed order (c-push-permission, C-15). */
export function isFirstOrder(page: OrderPage, placedId: string): boolean {
  if (page.nextCursor !== null) return false;
  return page.items.every((o) => o.id === placedId || NOT_PLACED.has(o.status));
}

/** Offer the order-alert card after the first order unless notifications are already granted. */
export function shouldOfferOrderAlerts(firstOrder: boolean, permission: string): boolean {
  return firstOrder && permission !== "granted";
}
