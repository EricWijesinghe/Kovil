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
  /** PENDING while a buyer cancel request waits for the seller. */
  cancelRequest?: "PENDING" | null;
};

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
  return (await res.json()) as T;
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

/** Approve a buyer cancel request with a full refund (S-24). */
export const approveSellerCancelRequest = (id: string): Promise<SellerOrder> =>
  sellerFetch(`/v1/seller/orders/${encodeURIComponent(id)}/cancel-request/approve`, { method: "POST" });

/** Reject a buyer cancel request after shipment, with the tracking number on record (S-24). */
export const rejectSellerCancelRequest = (id: string, trackingNo: string): Promise<SellerOrder> =>
  sellerFetch(`/v1/seller/orders/${encodeURIComponent(id)}/cancel-request/reject`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ trackingNo }),
  });

export const countSellerReturns = async (status: "REQUESTED"): Promise<number> => {
  const rows = await sellerFetch<unknown[]>(`/v1/seller/returns?status=${status}`);
  return rows.length;
};

export const getSellerSettlement = (): Promise<SettlementStatement> => sellerFetch("/v1/seller/settlements");
