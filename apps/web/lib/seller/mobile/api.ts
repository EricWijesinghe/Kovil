import { apiBase } from "@/lib/api";

export type SellerOrderStatus =
  | "PENDING_PAYMENT"
  | "PAID"
  | "PREPARING"
  | "SHIPPED"
  | "DELIVERED"
  | "CANCELLED";

export type SellerOrderItem = {
  id: string;
  productTitle: string;
  size: string;
  color: string;
  qty: number;
  lineTotalKrw: number;
};

export type SellerOrder = {
  id: string;
  status: SellerOrderStatus;
  subtotalKrw: number;
  items: SellerOrderItem[];
  shipment: { carrierCode: string; trackingNo: string; shippedAt: string } | null;
};

/** A buyer's pending cancel request on one of the seller's orders (GET /v1/seller/orders/cancel-requests). */
/** shipped: the seller already shipped, so the request can only be rejected (S-24), not approved. */
export type SellerCancelRequest = { id: string; orderId: string; reasonCode: string; requestedAt: string; shipped: boolean };

export type CursorPage<T> = { items: T[]; nextCursor: string | null };

export type SettlementStatement = { expectedKrw: number };

/** Cookie session (credentials: include), same contract as the console client. */
export class SellerApiError extends Error {
  constructor(readonly status: number, path: string) {
    super(`${path} failed: HTTP ${status}`);
  }
}

async function sellerFetch<T>(path: string, init: RequestInit = {}): Promise<T> {
  const res = await fetch(`${apiBase()}${path}`, { ...init, credentials: "include", cache: "no-store" });
  if (!res.ok) throw new SellerApiError(res.status, path);
  return (res.status === 204 ? undefined : await res.json()) as T;
}

export const listSellerOrders = (limit = 50): Promise<CursorPage<SellerOrder>> =>
  sellerFetch(`/v1/seller/orders?limit=${limit}`);

/** Confirm order = move a paid group to PREPARING (seller order state machine). */
export const confirmSellerOrder = (id: string): Promise<SellerOrder> =>
  sellerFetch(`/v1/seller/orders/${encodeURIComponent(id)}/preparing`, { method: "POST" });

/** Sold-out cancel: full refund now, recorded in the seller's sold-out rate (S-23). */
export const soldOutSellerOrder = (id: string, reasonCode: string): Promise<SellerOrder> =>
  sellerFetch(`/v1/seller/orders/${encodeURIComponent(id)}/sold-out`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ reasonCode }),
  });

export const listSellerCancelRequests = (): Promise<SellerCancelRequest[]> =>
  sellerFetch("/v1/seller/orders/cancel-requests");

/** Approve a buyer cancel request with a full refund; the server refuses once the order has shipped (S-24). */
export const approveSellerCancelRequest = (requestId: string): Promise<void> =>
  sellerFetch(`/v1/seller/orders/cancel-requests/${encodeURIComponent(requestId)}/approve`, { method: "POST" });

/** Reject a buyer cancel request: only after shipment, with the tracking number on record (S-24). */
export const rejectSellerCancelRequest = (requestId: string, trackingNo: string): Promise<void> =>
  sellerFetch(`/v1/seller/orders/cancel-requests/${encodeURIComponent(requestId)}/reject`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ trackingNo }),
  });

export const countSellerReturns = async (status: "REQUESTED"): Promise<number> => {
  const rows = await sellerFetch<unknown[]>(`/v1/seller/returns?status=${status}`);
  return rows.length;
};

export const getSellerSettlement = (): Promise<SettlementStatement> => sellerFetch("/v1/seller/settlements");

export type SellerPenaltyEntry = { kind: "SOLD_OUT_WARNING" | "EXPOSURE_BLOCK"; createdAt: string; expiresAt: string | null };
export type SellerPenaltyStatus = {
  warningsSinceBlock: number;
  warningLimit: number;
  exposureBlockedUntil: string | null;
  history: SellerPenaltyEntry[];
};
export type SellerNotice = { id: string; kind: "COMMISSION_CHANGE"; ratePercent: number; effectiveAt: string; createdAt: string };

export const getSellerPenalties = (): Promise<SellerPenaltyStatus> => sellerFetch("/v1/seller/penalties");

export const listSellerNotices = (): Promise<SellerNotice[]> => sellerFetch("/v1/seller/notices");
