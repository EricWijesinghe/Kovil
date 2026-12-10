import { apiBase } from "@/lib/api";

export type SellerOrderStatus = "PENDING_PAYMENT" | "PAID" | "PREPARING" | "SHIPPED" | "DELIVERED" | "CANCELLED";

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
  orderNo: string;
  status: SellerOrderStatus;
  subtotalKrw: number;
  items: SellerOrderItem[];
  shipment: { carrierCode: string; trackingNo: string; shippedAt: string } | null;
  /** Null until payment; shipDeadlineAt is null once the group has shipped. */
  paidAt: string | null;
  shipDeadlineAt: string | null;
};

/** A buyer's pending cancel request on one of the seller's orders (GET /v1/seller/orders/cancel-requests). */
/** shipped: the seller already shipped, so the request can only be rejected (S-24), not approved. */
export type SellerCancelRequest = { id: string; orderId: string; reasonCode: string; requestedAt: string; shipped: boolean };

export type CursorPage<T> = { items: T[]; nextCursor: string | null };

export type SellerProductRow = { id: string; title: string; status: string };

export type ChatThreadRow = { id: string; unreadCount: number };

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

// shortcut: one load reads at most 20 pages of 50 rows (1000), add server-side counts when a seller outgrows it
export const MAX_PAGES = 20;

/** Reads cursor pages in order until the last one or the page cap, returning every row seen. */
export async function collectPages<T>(
  fetchPage: (cursor: string | null) => Promise<CursorPage<T>>,
  maxPages = MAX_PAGES,
): Promise<T[]> {
  const items: T[] = [];
  let cursor: string | null = null;
  for (let page = 0; page < maxPages; page += 1) {
    const result = await fetchPage(cursor);
    items.push(...result.items);
    if (result.nextCursor === null) break;
    cursor = result.nextCursor;
  }
  return items;
}

const withCursor = (path: string, cursor: string | null): string =>
  cursor === null ? path : `${path}&cursor=${encodeURIComponent(cursor)}`;

const listSellerOrdersPage = (cursor: string | null): Promise<CursorPage<SellerOrder>> =>
  sellerFetch(withCursor("/v1/seller/orders?limit=50", cursor));

const listSellerProductsPage = (cursor: string | null): Promise<CursorPage<SellerProductRow>> =>
  sellerFetch(withCursor("/v1/seller/products?limit=50", cursor));

export const listAllSellerOrders = (): Promise<SellerOrder[]> => collectPages(listSellerOrdersPage);

export const listAllSellerProducts = (): Promise<SellerProductRow[]> => collectPages(listSellerProductsPage);

export const listSellerThreads = (): Promise<ChatThreadRow[]> => sellerFetch("/v1/chat/threads");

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
