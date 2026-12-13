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

/** Order numbers look like KV-20261208-000001; a bare 20261208-0001 style date number is accepted too. */
const ORDER_NO_SHAPE = /^(KV-)?\d{8}-\d{1,6}$/i;
/** Seller ids are short integers; courier waybills are long (9+ digits), often typed with spaces or hyphens. */
const MAX_SELLER_ID_DIGITS = 8;

/**
 * Prototype a-invoice / a-order-search: one box for 주문번호 · 회원 · 판매자 · 송장번호. The shape of the
 * term picks the filter: member public id (UUID), order number, seller id (short number) or waybill.
 */
export const classifyOrderQuery = (raw: string): OrderSearch => {
  const term = raw.trim();
  if (term === "") return {};
  if (UUID_PATTERN.test(term)) return { buyerId: term };
  if (ORDER_NO_SHAPE.test(term)) return { orderNo: term.toUpperCase() };
  const digits = term.replace(/[\s-]/g, "");
  if (/^\d+$/.test(digits)) {
    return digits.length <= MAX_SELLER_ID_DIGITS && !/[\s-]/.test(term) ? { sellerId: digits } : { trackingNo: digits };
  }
  return ORDER_NO_PATTERN.test(term) ? { orderNo: term.toUpperCase() } : { trackingNo: term };
};
