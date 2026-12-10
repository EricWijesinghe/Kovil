import type { SellerOrder, SellerOrderStatus, ShipmentInput } from "./api";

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

const CARRIER_PATTERN = /^[a-z0-9_]{2,32}$/;
const TRACKING_PATTERN = /^[A-Za-z0-9-]{4,40}$/;

export interface ShipmentDraft {
  readonly carrier: string;
  readonly tracking: string;
}

export type ShipmentFieldError = "carrier" | "tracking";

/** Checks the openapi ShipmentRequest patterns. Carrier is lowercased first, as the API expects. */
export function shipmentFieldError(draft: ShipmentDraft): ShipmentFieldError | null {
  if (!CARRIER_PATTERN.test(draft.carrier.trim().toLowerCase())) return "carrier";
  if (!TRACKING_PATTERN.test(draft.tracking.trim())) return "tracking";
  return null;
}

export function toShipmentInput(draft: ShipmentDraft): ShipmentInput {
  return { carrierCode: draft.carrier.trim().toLowerCase(), trackingNo: draft.tracking.trim() };
}

/** Short order reference until the seller DTO carries orderNo. The tail, not the head: UUIDv7 heads share a timestamp prefix. */
export const shortId = (id: string): string => id.slice(-8);
