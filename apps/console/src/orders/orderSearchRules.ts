import type { OrderSearch } from "../api/admin";

// Mirrors AdminOrderController/OrderService validation so bad input never reaches the query.
export const ORDER_NO_PATTERN = /^[A-Za-z0-9-]{4,40}$/;
export const TRACKING_PATTERN = /^[A-Za-z0-9 -]{4,40}$/;
export const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const SELLER_ID_PATTERN = /^\d{1,18}$/;

export type OrderSearchField = "orderNo" | "trackingNo" | "sellerId" | "buyerId";
export type OrderSearchErrors = Partial<Record<OrderSearchField, true>>;

const PATTERNS: Record<OrderSearchField, RegExp> = {
  orderNo: ORDER_NO_PATTERN,
  trackingNo: TRACKING_PATTERN,
  sellerId: SELLER_ID_PATTERN,
  buyerId: UUID_PATTERN,
};

/** Blank fields are not searched. A filled field must match its pattern. */
export const validateOrderSearch = (draft: OrderSearch): OrderSearchErrors => {
  const errors: OrderSearchErrors = {};
  for (const field of Object.keys(PATTERNS) as OrderSearchField[]) {
    const value = (draft[field] ?? "").trim();
    if (value !== "" && !PATTERNS[field].test(value)) errors[field] = true;
  }
  return errors;
};

/** Drops blank fields and trims the rest, so the query string carries only real filters. */
export const toOrderSearch = (draft: OrderSearch): OrderSearch => {
  const out: OrderSearch = {};
  for (const field of Object.keys(PATTERNS) as OrderSearchField[]) {
    const value = (draft[field] ?? "").trim();
    if (value !== "") out[field] = value;
  }
  return out;
};
