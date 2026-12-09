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
  /** Exchange shipment courier and tracking number, set when a passed EXCHANGE completes. */
  exchangeCarrier: string | null;
  exchangeTrackingNo: string | null;
  /** Set when the seller confirmed the return arrived; starts the 3-business-day auto-refund clock. */
  receivedAt: string | null;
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

// Mirrors openapi.yaml PenaltyView (S-31 warnings and exposure limit).
export interface WarningView {
  id: number;
  kind: "SOLD_OUT_WARNING" | "RESPONSE_DELAY_WARNING";
  createdAt: string;
}

export interface PenaltyView {
  warnings: WarningView[];
  cumulative: number;
  exposureBlockedUntil: string | null;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const getSellerPenalties = (token: string | undefined) =>
  apiRequest<PenaltyView>("/v1/seller/penalties", auth(token));

export const listSellerReturns = (token: string | undefined, status?: ReturnStatus) =>
  apiRequest<ReturnView[]>(`/v1/seller/returns${status ? `?status=${status}` : ""}`, auth(token));

export const approveReturn = (token: string | undefined, id: string) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/approve`, { method: "POST", ...auth(token) });

export const rejectReturn = (token: string | undefined, id: string, reason: string) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/reject`, { method: "POST", body: { reason }, ...auth(token) });

/** Registers the return shipment after approval (openapi PickupRequest). */
export const schedulePickupReturn = (token: string | undefined, id: string, input: { carrier: string; trackingNo: string }) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/pickup`, { method: "POST", body: input, ...auth(token) });

/** "Confirm return": the returned goods arrived at the seller. */
export const receiveReturn = (token: string | undefined, id: string) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/receive`, { method: "POST", ...auth(token) });

export interface InspectionInput {
  passed: boolean;
  note?: string | undefined;
  exchangeCarrier?: string | undefined;
  exchangeTrackingNo?: string | undefined;
}

export const inspectReturn = (token: string | undefined, id: string, input: InspectionInput) =>
  apiRequest<ReturnView>(`/v1/seller/returns/${enc(id)}/inspection`, { method: "POST", body: input, ...auth(token) });

/** Published reviews of one product (public endpoint; hidden reviews never appear). */
export const listProductReviews = (productId: string) =>
  apiRequest<ReviewPageView>(`/v1/products/${enc(productId)}/reviews?limit=20`);

export const replySellerReview = (token: string | undefined, reviewId: string, body: string) =>
  apiRequest<ReviewView>(`/v1/seller/reviews/${enc(reviewId)}/reply`, { method: "PUT", body: { body }, ...auth(token) });
