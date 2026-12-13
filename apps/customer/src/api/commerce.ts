import { apiRequest } from "./client";
import type {
  Cart, CheckoutOrder, Consent, CursorPage, InboxKind, KindPreference, NotificationPreferences,
  NotificationPreferencesPatch, Order, OrderSummary, PaymentConfirmResult, ResumableCheckout, SellerCancelRequest,
  SellerOrder, SellerOrderStatus, Shipment,
} from "./commerceTypes";
import type { SoldOutReason } from "../seller/orderActions";

/** Client-generated Idempotency-Key for money and order POSTs (stored >= 15 days server-side). */
export const newIdempotencyKey = (): string => globalThis.crypto.randomUUID();

const auth = (token: string | undefined) => ({ token });

export const getCart = (token: string, locale?: string) => apiRequest<Cart>("/v1/cart", { token, locale });

/** PUT is idempotent, so no Idempotency-Key. Returns the server cart after the change. */
export const setCartQty = (token: string, skuId: string, qty: number) =>
  apiRequest<Cart>(`/v1/cart/items/${encodeURIComponent(skuId)}`, { method: "PUT", token, body: { qty } });

/** Sign-in merge of guest lines. Server keeps the larger qty per sku, so a replay is a no-op. */
export const mergeGuestCart = (token: string, items: { skuId: string; qty: number }[]) =>
  apiRequest<Cart>("/v1/cart/merge", { method: "POST", token, body: { items } });

export const removeCartItem = (token: string, skuId: string) =>
  apiRequest<Cart>(`/v1/cart/items/${encodeURIComponent(skuId)}`, { method: "DELETE", token });

/** English memo chip codes plus the building entrance code; the server renders Korean for the courier. */
export interface DeliveryNote {
  memoCodes: string[];
  entranceCode: string | null;
}

/** Buy-now line: a SKU public id and quantity. The server prices it; the cart is not touched. */
export interface BuyNowItem {
  skuId: string;
  qty: number;
}

/** Without items, checks out the server cart; with items (buy-now), only those lines. */
export const createCheckout = (token: string, addressId: string, idempotencyKey: string, couponIds: string[] = [], points = 0, deliveryNote?: DeliveryNote, items: BuyNowItem[] = []) =>
  apiRequest<CheckoutOrder>("/v1/orders", {
    method: "POST",
    token,
    body: { addressId, couponIds, points, deliveryNote: deliveryNote ?? null, ...(items.length > 0 ? { items } : {}) },
    idempotencyKey,
  });


/** Unpaid orders whose payment can still be reopened (resume banner). */
export const listResumableCheckouts = (token: string) =>
  apiRequest<ResumableCheckout[]>("/v1/orders/resumable", auth(token));

/** Re-checks stock, coupons and amount before payment reopens. Replays change nothing, so no Idempotency-Key. */
export const resumeCheckout = (token: string, orderId: string) =>
  apiRequest<ResumableCheckout>(`/v1/orders/${encodeURIComponent(orderId)}/resume`, { method: "POST", token });

/** Buyer orders, newest first. status is one chip name (PAID, SHIPPED, ...); omit it for all orders. */
export const listMyOrders = (token: string, cursor?: string, status?: string) => {
  const params = new URLSearchParams({ limit: "20" });
  if (cursor) params.set("cursor", cursor);
  if (status) params.set("status", status);
  return apiRequest<CursorPage<OrderSummary>>(`/v1/orders?${params.toString()}`, auth(token));
};

export const getMyOrder = (token: string, id: string) => apiRequest<Order>(`/v1/orders/${encodeURIComponent(id)}`, auth(token));

export const cancelMyOrder = (token: string, id: string, reasonCode: string) =>
  apiRequest<Order>(`/v1/orders/${encodeURIComponent(id)}/cancel`, {
    method: "POST", token, body: { reasonCode }, idempotencyKey: newIdempotencyKey(),
  });

/** Seller-approved cancel after preparation starts (C-47). Same endpoint: the server files a request once any seller is PREPARING. */
export const requestMyOrderCancel = (token: string, id: string, reasonCode: string) =>
  apiRequest<Order>(`/v1/orders/${encodeURIComponent(id)}/cancel`, {
    method: "POST", token, body: { reasonCode }, idempotencyKey: newIdempotencyKey(),
  });

/** Called from the Toss success redirect. The server re-checks the amount against the order before approval. */
export const confirmPayment = (token: string, input: { paymentKey: string; orderId: string; amount: number }) =>
  apiRequest<PaymentConfirmResult>("/v1/payments/confirm", { method: "POST", token, body: input, idempotencyKey: newIdempotencyKey() });

export const listMySellerOrders = (token: string, status?: SellerOrderStatus) =>
  apiRequest<CursorPage<SellerOrder>>(`/v1/seller/orders?limit=20${status ? `&status=${status}` : ""}`, auth(token));

export const markSellerOrderPreparing = (token: string, id: string) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(id)}/preparing`, { method: "POST", token });

export const markSellerOrderShipped = (token: string, id: string, shipment: Pick<Shipment, "carrierCode" | "trackingNo">) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(id)}/shipment`, { method: "POST", token, body: shipment });

export const markSellerOrderSoldOut = (token: string, id: string, reasonCode: SoldOutReason) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(id)}/sold-out`, { method: "POST", token, body: { reasonCode } });

export const listSellerCancelRequests = (token: string) =>
  apiRequest<SellerCancelRequest[]>("/v1/seller/orders/cancel-requests", auth(token));

/** Approve by cancel-request id: full refund; the server answers 409 once the order has shipped. */
export const approveSellerCancelRequest = (token: string, requestId: string) =>
  apiRequest<void>(`/v1/seller/orders/cancel-requests/${encodeURIComponent(requestId)}/approve`, { method: "POST", token });

/** Reject only after shipment, with the tracking number on record (S-24); 409 before shipment, 422 on mismatch. */
export const rejectSellerCancelRequest = (token: string, requestId: string, trackingNo: string) =>
  apiRequest<void>(`/v1/seller/orders/cancel-requests/${encodeURIComponent(requestId)}/reject`, { method: "POST", token, body: { trackingNo } });

export const markSellerOrderItemShipped = (token: string, orderId: string, itemId: string, shipment: Pick<Shipment, "carrierCode" | "trackingNo">) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(orderId)}/items/${encodeURIComponent(itemId)}/shipment`, { method: "POST", token, body: shipment });

export const getNotificationPreferences = (token: string) =>
  apiRequest<NotificationPreferences>("/v1/me/notification-preferences", auth(token));

export const updateNotificationPreferences = (
  token: string,
  patch: NotificationPreferencesPatch,
) => apiRequest<NotificationPreferences>("/v1/me/notification-preferences", { method: "PATCH", token, body: patch });

export const listNotificationKinds = (token: string) =>
  apiRequest<{ items: KindPreference[] }>("/v1/me/notification-kinds", auth(token));

export const setNotificationKind = (token: string, kind: InboxKind, enabled: boolean) =>
  apiRequest<KindPreference>(`/v1/me/notification-kinds/${kind}`, { method: "PUT", token, body: { enabled } });

export const listMyConsents = (token: string) => apiRequest<{ items: Consent[] }>("/v1/me/consents", auth(token));

export const setMarketingConsent = (token: string, granted: boolean, version: string) =>
  apiRequest<Consent>("/v1/me/consents/marketing", { method: "PUT", token, body: { granted, version } });

/** Current profile including the optional nationality (login sessions do not carry it). */
export const getMe = (token: string) =>
  apiRequest<{ id: string; name: string; locale: string; roles: string[]; nationality: string | null }>("/v1/me", auth(token));

/** Optional nationality for the profile; null clears it (PUT /v1/me/nationality). */
export const setMyNationality = (token: string, nationality: string | null) =>
  apiRequest<{ id: string; name: string; locale: string; roles: string[]; nationality: string | null }>("/v1/me/nationality", { method: "PUT", token, body: { nationality } });

/** Name is the only profile field the API accepts today (PATCH /v1/me, MeUpdate). */
export const updateMyName = (token: string, name: string) =>
  apiRequest<{ id: string; name: string; locale: string; roles: string[] }>("/v1/me", { method: "PATCH", token, body: { name } });
