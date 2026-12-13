/** Order list chips (prototype c-orders). Values are the chip names the backend accepts as ?status=. */
export const ORDER_FILTERS = ["ALL", "PAID", "PREPARING", "SHIPPED", "DELIVERED", "CANCELLED"] as const;

export type OrderFilter = (typeof ORDER_FILTERS)[number];

/** Query value for GET /v1/orders; ALL sends no filter. */
export function orderFilterParam(filter: OrderFilter): string | undefined {
  return filter === "ALL" ? undefined : filter;
}
