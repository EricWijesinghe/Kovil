import { apiRequest } from "./client";
import type { SellerOrder, Shipment, SoldOutReason } from "./commerceTypes";

// Seller-only order actions, kept out of commerce.ts so the customer home bundle does not carry them.
/** Sold-out cancel with one reason; the buyer is refunded in full (S-23). */
export const markSellerOrderSoldOut = (token: string, id: string, reasonCode: SoldOutReason) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(id)}/sold-out`, { method: "POST", token, body: { reasonCode } });

/** Approves the buyer's cancel request: full refund (S-24). */
export const approveSellerCancelRequest = (token: string, id: string) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(id)}/cancel-request/approve`, { method: "POST", token });

/** Rejects the buyer's cancel request by recording the shipment; tracking is required (S-24). */
export const rejectSellerCancelRequest = (token: string, id: string, shipment: Pick<Shipment, "carrierCode" | "trackingNo">) =>
  apiRequest<SellerOrder>(`/v1/seller/orders/${encodeURIComponent(id)}/cancel-request/reject`, { method: "POST", token, body: shipment });
