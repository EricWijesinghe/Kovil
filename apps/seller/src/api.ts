import type { LegalDocument } from "./termsRules";
import { API_BASE } from "./config";
import { SellerApiError } from "./apiError";
import type { SellerSession } from "./session";
import type { SoldOutReason } from "./cancelRules";
import { parseSellerTermsConsent, type SellerTermsConsent, type SellerTermsConsentDraft } from "./termsRules";

export { SellerApiError };

export interface CursorPage<T> {
  readonly items: readonly T[];
  readonly nextCursor: string | null;
}

export interface SellerOrderItem {
  readonly productTitle: string;
  readonly size: string;
  readonly color: string;
  readonly qty: number;
  readonly lineTotalKrw: number;
}

/** openapi SellerOrderStatus. Seller orders have no cancelled state; cancels show up as cancel requests. */
export type SellerOrderStatus = "PENDING" | "PAID" | "PREPARING" | "SHIPPED" | "DELIVERED" | "CONFIRMED" | "RETURNED" | "SETTLED";

export interface SellerShipment {
  readonly carrierCode: string;
  readonly trackingNo: string;
  readonly shippedAt: string;
}

export interface SellerOrder {
  readonly id: string;
  readonly status: string;
  readonly subtotalKrw: number;
  readonly items: readonly SellerOrderItem[];
  readonly shipment: SellerShipment | null;
  /** Dispatch deadline while the group awaits its waybill (PAID or PREPARING); null otherwise. */
  readonly shipDueAt?: string | null | undefined;
}

/** Backend GET /v1/seller/orders/cancel-requests item (pending buyer cancel on one seller group). */
export interface SellerCancelRequest {
  readonly id: string;
  readonly orderId: string;
  readonly reasonCode: string;
  readonly requestedAt: string;
  /** True once this seller's group has a tracking number; only then can the request be rejected. */
  readonly shipped: boolean;
}

export interface ShipmentInput {
  readonly carrierCode: string;
  readonly trackingNo: string;
}

/** GET /v1/seller/carriers item: `code` is what ShipmentInput.carrierCode sends. */
export interface CarrierOption {
  readonly code: string;
  readonly labelKo: string;
  readonly labelEn: string;
}

export function listSellerCarriers(session: SellerSession): Promise<readonly CarrierOption[]> {
  return sellerRequest<readonly CarrierOption[]>(session, "/v1/seller/carriers");
}

export type WaybillLookup = "FOUND" | "NOT_FOUND" | "UNAVAILABLE";

/** POST /v1/seller/waybill-checks: the carrier lookup a ship call runs, without saving anything. */
export interface WaybillCheckResult {
  readonly carrierCode: string;
  readonly trackingNo: string;
  readonly result: WaybillLookup;
}

export function checkSellerWaybill(session: SellerSession, input: ShipmentInput): Promise<WaybillCheckResult> {
  return sellerRequest<WaybillCheckResult>(session, "/v1/seller/waybill-checks", { method: "POST", body: input });
}

/** Public seller legal texts behind the terms screen's 보기 links. */
export function listSellerLegalDocuments(): Promise<readonly LegalDocument[]> {
  return request<readonly LegalDocument[]>("/v1/legal/documents/current?audience=seller");
}

export async function signIn(email: string, password: string): Promise<SellerSession> {
  return request<SellerSession>("/v1/auth/password/sign-in", { method: "POST", body: { email, password } });
}

export interface SellerOrderQuery {
  readonly cursor?: string | undefined;
  readonly status?: SellerOrderStatus | undefined;
}

/** Builds `?cursor=…&status=…` from the set parameters only. */
export function orderListPath(query: SellerOrderQuery): string {
  const params = new URLSearchParams();
  if (query.cursor) params.set("cursor", query.cursor);
  if (query.status) params.set("status", query.status);
  const qs = params.toString();
  return qs ? `/v1/seller/orders?${qs}` : "/v1/seller/orders";
}

export function listSellerOrders(session: SellerSession, query: SellerOrderQuery = {}): Promise<CursorPage<SellerOrder>> {
  return sellerRequest<CursorPage<SellerOrder>>(session, orderListPath(query));
}

export function markSellerOrderPreparing(session: SellerSession, id: string): Promise<SellerOrder> {
  return sellerRequest<SellerOrder>(session, `/v1/seller/orders/${id}/preparing`, { method: "POST" });
}

export function markSellerOrderShipped(session: SellerSession, id: string, input: ShipmentInput): Promise<SellerOrder> {
  return sellerRequest<SellerOrder>(session, `/v1/seller/orders/${id}/shipment`, { method: "POST", body: input });
}

export function markSellerOrderSoldOut(session: SellerSession, id: string, reasonCode: SoldOutReason): Promise<SellerOrder> {
  return sellerRequest<SellerOrder>(session, `/v1/seller/orders/${id}/sold-out`, { method: "POST", body: { reasonCode } });
}

/** GET /v1/seller/quality: the caller's last-30-day sold-out rate against the 10% warning limit. */
export interface SellerQualityMetrics {
  readonly soldOutRatePercent: number;
  readonly soldOutLimitPercent: number;
}

export function getSellerQuality(session: SellerSession): Promise<SellerQualityMetrics> {
  return sellerRequest<SellerQualityMetrics>(session, "/v1/seller/quality");
}

export function listSellerCancelRequests(session: SellerSession): Promise<readonly SellerCancelRequest[]> {
  return sellerRequest<readonly SellerCancelRequest[]>(session, "/v1/seller/orders/cancel-requests");
}

export function approveSellerCancelRequest(session: SellerSession, id: string): Promise<void> {
  return sellerRequest<void>(session, `/v1/seller/orders/cancel-requests/${id}/approve`, { method: "POST" });
}

/** Reject after shipment only; the server checks the tracking number against the one on record. */
export function rejectSellerCancelRequest(session: SellerSession, id: string, trackingNo: string): Promise<void> {
  return sellerRequest<void>(session, `/v1/seller/orders/cancel-requests/${id}/reject`, {
    method: "POST",
    body: { trackingNo: trackingNo.trim() },
  });
}

/** GET /v1/seller/dashboard/summary (backend PR #756). Counts only; the ship deadline is not stored, so there is no due-soon list. */
export interface SellerDashboardSummary {
  readonly newOrders: number;
  readonly shipDue: number;
  readonly invoiceMissing: number;
  readonly cancelRequests: number;
  readonly claims: number;
  readonly chatAwaitingReply: number;
}

export function getSellerDashboardSummary(session: SellerSession): Promise<SellerDashboardSummary> {
  return sellerRequest<SellerDashboardSummary>(session, "/v1/seller/dashboard/summary");
}

export type { SellerTermsConsent } from "./termsRules";

export async function getSellerTermsConsent(session: SellerSession): Promise<SellerTermsConsent> {
  const parsed = parseSellerTermsConsent(await sellerRequest<unknown>(session, "/v1/seller/terms/consent"));
  if (parsed === null) throw new Error("INVALID_TERMS_CONSENT");
  return parsed;
}

/** Stale version or requiredAccepted=false is refused with 400 VALIDATION_FAILED; repeat calls are no-ops. */
export function acceptSellerTermsConsent(session: SellerSession, draft: SellerTermsConsentDraft): Promise<void> {
  return sellerRequest<void>(session, "/v1/seller/terms/consent", { method: "POST", body: draft });
}

export interface RequestInit {
  readonly method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  readonly body?: unknown;
  readonly token?: string;
}

/** Authenticated seller call. Every seller screen goes through here so token and error handling stay in one place. */
export function sellerRequest<T>(session: SellerSession, path: string, init: Omit<RequestInit, "token"> = {}): Promise<T> {
  return request<T>(path, { ...init, token: session.accessToken });
}

/** Authenticated file download (CSV statements). Returns the body as a Blob; errors use the same problem codes. */
export async function sellerDownload(session: SellerSession, path: string): Promise<Blob> {
  const res = await send(path, { token: session.accessToken });
  return res.blob();
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const res = await send(path, init);
  const text = await res.text();
  return (text === "" ? undefined : JSON.parse(text)) as T;
}

async function send(path: string, init: RequestInit): Promise<Response> {
  const res = await fetch(`${API_BASE}${path}`, {
    method: init.method ?? "GET",
    headers: {
      Accept: "application/json",
      ...(init.body === undefined ? {} : { "Content-Type": "application/json" }),
      ...(init.token ? { Authorization: `Bearer ${init.token}` } : {}),
    },
    ...(init.body === undefined ? {} : { body: JSON.stringify(init.body) }),
  });
  if (!res.ok) {
    const problem = (await res.json().catch(() => ({}))) as { code?: unknown; detail?: unknown };
    throw new SellerApiError(
      res.status,
      typeof problem.code === "string" ? problem.code : `HTTP_${res.status}`,
      typeof problem.detail === "string" ? problem.detail : "",
    );
  }
  return res;
}
