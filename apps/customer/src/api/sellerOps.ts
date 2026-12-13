import { apiRequest } from "./client";

// Mirrors openapi.yaml ReturnView / ReviewView (seller returns + review replies).
export type ReturnStatus =
  | "REQUESTED" | "REJECTED" | "APPROVED" | "PICKUP_SCHEDULED" | "RECEIVED" | "COMPLETED" | "INSPECTION_FAILED";
export type ReturnKind = "RETURN" | "EXCHANGE";
export type ReturnReason = "SIZE_MISMATCH" | "DEFECTIVE" | "WRONG_ITEM" | "NOT_AS_DESCRIBED" | "CHANGED_MIND";

export interface ReturnView {
  id: string;
  orderId: string;
  sellerOrderId: string;
  orderLineId: string;
  kind: ReturnKind;
  reasonCode: ReturnReason;
  qty: number;
  status: ReturnStatus;
  refundAmountKrw: number | null;
  replacementLineId: string | null;
  pickupCarrier: string | null;
  pickupTrackingNo: string | null;
  requestedAt: string;
  /** Set once status is REJECTED. */
  rejectReason: string | null;
  /** Set when the buyer asked Kovil for help with a rejection. */
  helpRequestedAt: string | null;
  /** Buyer's free-text note on the claim (S-27). */
  reasonNote: string;
  /** Replacement waybill of a passed exchange (S-29); null until the seller ships it. */
  exchangeCarrier: string | null;
  exchangeTrackingNo: string | null;
  exchangeShippedAt: string | null;
}

export interface PickupInfoView {
  copyText: string;
  returnShippingDeductionKrw: number;
}

export interface ReviewView {
  id: string;
  productId: string;
  rating: number;
  title: string | null;
  body: string;
  status: "PUBLISHED" | "HIDDEN";
  sellerReply: string | null;
  sellerReplyAt: string | null;
  createdAt: string;
}

export interface ReviewPageView {
  items: ReviewView[];
  nextCursor: string | null;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const listSellerReturns = (token: string | undefined, status?: ReturnStatus) =>
  apiRequest<ReturnView[]>(`/v1/seller/returns${status ? `?status=${status}` : ""}`, auth(token));

export const getReturnPickupInfo = (token: string | undefined, id: string) =>
  apiRequest<PickupInfoView>(`/v1/seller/returns/${enc(id)}/pickup-info`, auth(token));

export const approveReturn = (token: string | undefined, id: string) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/approve`, { method: "POST", ...auth(token) });

export const rejectReturn = (token: string | undefined, id: string, reason: string) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/reject`, { method: "POST", body: { reason }, ...auth(token) });

/** S-29: replacement waybill for an exchange that passed inspection (409 WAYBILL_IN_USE on a reused number). */
export const shipReturnExchange = (token: string | undefined, id: string, input: { carrierCode: string; trackingNo: string }) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/exchange-shipment`, { method: "POST", body: input, ...auth(token) });

export const inspectReturn = (token: string | undefined, id: string, input: { passed: boolean; note?: string | undefined }) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/inspection`, { method: "POST", body: input, ...auth(token) });

/** Published reviews of one product (public endpoint; hidden reviews never appear). */
export const listProductReviews = (productId: string) =>
  apiRequest<ReviewPageView>(`/v1/products/${enc(productId)}/reviews?limit=20`);

export const replySellerReview = (token: string | undefined, reviewId: string, body: string) =>
  apiRequest<ReviewView>(`/v1/seller/reviews/${enc(reviewId)}/reply`, { method: "PUT", body: { body }, ...auth(token) });
