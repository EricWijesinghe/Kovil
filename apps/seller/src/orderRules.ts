import type { CarrierOption, SellerOrder, SellerOrderStatus, ShipmentInput } from "./api";
import type { SellerLocale } from "./i18n";

/** Order list tabs that map to one API status filter. 배송준비 is the invoice screen, cancels has its own list. */
export const ORDER_TAB_STATUS = {
  paid: "PAID",
  shipped: "SHIPPED",
  delivered: "DELIVERED",
} as const satisfies Record<string, SellerOrderStatus>;

export type OrderListTab = keyof typeof ORDER_TAB_STATUS;

export const isOrderListTab = (value: string): value is OrderListTab => Object.hasOwn(ORDER_TAB_STATUS, value);

/** Unknown route segments fall back to the paid tab instead of an empty list. */
export function statusForTab(tab: string): SellerOrderStatus {
  return isOrderListTab(tab) ? ORDER_TAB_STATUS[tab] : "PAID";
}

/** Server rule: only PAID groups can be marked PREPARING. */
export const canConfirm = (order: SellerOrder): boolean => order.status === "PAID";

/** Openapi shipment rule and the pre-ship window for sold-out cancels: PAID or PREPARING. */
export const canShip = (order: SellerOrder): boolean => order.status === "PAID" || order.status === "PREPARING";

export const canSoldOut = canShip;

export function toggleSelection(selected: ReadonlySet<string>, id: string): ReadonlySet<string> {
  const next = new Set(selected);
  if (next.has(id)) next.delete(id);
  else next.add(id);
  return next;
}

export const totalQty = (order: SellerOrder): number => order.items.reduce((sum, item) => sum + item.qty, 0);

const TRACKING_PATTERN = /^[A-Za-z0-9-]{4,40}$/;

export interface ShipmentDraft {
  readonly carrier: string;
  readonly tracking: string;
}

export type ShipmentFieldError = "carrier" | "tracking";

/** The carrier must be one of GET /v1/seller/carriers; the waybill follows the openapi ShipmentRequest pattern. */
export function shipmentFieldError(draft: ShipmentDraft, carrierCodes: ReadonlySet<string>): ShipmentFieldError | null {
  if (!carrierCodes.has(draft.carrier)) return "carrier";
  if (!TRACKING_PATTERN.test(draft.tracking.trim())) return "tracking";
  return null;
}

export function toShipmentInput(draft: ShipmentDraft): ShipmentInput {
  return { carrierCode: draft.carrier, trackingNo: draft.tracking.trim() };
}

export const carrierLabel = (option: CarrierOption, locale: SellerLocale): string => (locale === "ko" ? option.labelKo : option.labelEn);

/** Server codes with their own reason sentence under sellerCenter.invoice.reason; anything else gets the generic one. */
export const INVOICE_REASON_CODES: readonly string[] = [
  "CARRIER_UNSUPPORTED",
  "TRACKING_NO_IN_USE",
  "ORDER_STATE_CONFLICT",
  "VALIDATION_FAILED",
  "NOT_FOUND",
  "NETWORK_ERROR",
];
const REASON_CODES: ReadonlySet<string> = new Set(INVOICE_REASON_CODES);

/** i18n key of the sentence shown for a rejected waybill. The raw server code is never shown. */
export function rejectionReasonKey(code: string | undefined): string {
  return code !== undefined && REASON_CODES.has(code) ? `invoice.reason.${code}` : "invoice.reason.unknown";
}

/** Short order reference until the seller DTO carries orderNo. The tail, not the head: UUIDv7 heads share a timestamp prefix. */
export const shortId = (id: string): string => id.slice(-8);
