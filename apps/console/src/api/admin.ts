import type { ApiClient } from "./client";
import { primaryRole, type Role } from "../auth/policy";
import type { ProductTakedownReason } from "../ops/productDeleteRules";
import { stepUpHeaders, type StepUpIssued } from "../auth/stepUp";
import type {
  AdminMeDto, AdminUser, AdminUserDto, AuditEntry, ChangeRequest, KpiSummary, LoginChallenge,
  AdminOrderDetail, AdminOrderItem, ExceptionRefundBody, PgCancelCheck, ReportedPost, SellerWeeklyStatement, Me, Page, PaymentExceptionRow, PaymentRefunds, Payout, VirtualAccountRow, PayoutStatus, ReconciliationReport, WeeklyStatement, ReviewDetail, ReviewItem, SellerItem, SettingItem,
  TrackingAnomalyItem, TrackingAnomalyType,
  FeeChangeResult, FeeVersion, PaymentFee, PaymentFeeMethod,
} from "./types";

/** Order search filters; empty values are dropped from the query string. */
export type OrderSearch = {
  orderNo?: string;
  trackingNo?: string;
  sellerId?: string;
  /** Member public id (buyer). */
  buyer?: string;
};

// shortcut: kpis are not in the P1 contract (openapi.yaml v0.2.0); they stay on mock paths until P2+. Orders follow v0.3.0.
const toMe = (m: AdminMeDto): Me => ({ id: m.id, displayName: m.displayName, role: primaryRole(m.roles ?? []), mfaEnrolled: m.mfaEnrolled });
const toUser = (u: AdminUserDto): AdminUser => ({ id: u.id, displayName: u.displayName, phoneMasked: u.phoneMasked, role: primaryRole(u.roles ?? []), status: u.status });
const toIso = (date: string | undefined): string | undefined => (date ? new Date(date).toISOString() : undefined);

/** Critical keys answer 202 with a ChangeRequest; non-critical answer 200 with a SystemSetting. */
const dateQuery = (date?: string) => (date ? `?date=${encodeURIComponent(date)}` : "");

export type SaveSettingResult = SettingItem | ChangeRequest;
export const isChangeRequest = (r: SaveSettingResult): r is ChangeRequest => "applicableAt" in r;

export const createAdminApi = (api: ApiClient) => ({
  me: () => api.get<AdminMeDto>("/v1/admin/me").then(toMe),
  challenge: (email: string) => api.send<LoginChallenge>("POST", "/v1/admin/auth/challenge", { email }),
  passkeyVerify: (challengeId: string, credential: unknown) =>
    api.send<void>("POST", "/v1/admin/auth/passkey", { challengeId, credential }),
  totpVerify: (challengeId: string, code: string) => api.send<void>("POST", "/v1/admin/auth/totp", { challengeId, code }),
  logout: () => api.send<void>("POST", "/v1/admin/auth/logout"),
  kpis: () => api.get<KpiSummary>("/v1/admin/kpis"),

  reviewQueue: (cursor?: string) => api.get<Page<ReviewItem>>("/v1/admin/products/review", { cursor }),
  reviewDetail: (id: string) => api.get<ReviewDetail>(`/v1/admin/products/${id}`),
  /** `version` is the optimistic-lock token from the review row (updatedAt-based); stale = 409 VERSION_CONFLICT. */
  approve: (id: string, version: string) => api.send<void>("POST", `/v1/admin/products/${id}/approve`, { version }),
  reject: (id: string, reason: string) => api.send<void>("POST", `/v1/admin/products/${id}/reject`, { reason }),
  /** Removes a product from sale at once with a coded reason; the seller is notified. OTHER needs a memo (server 400 otherwise). */
  takedownProduct: (id: string, body: { reason: ProductTakedownReason; memo?: string | undefined }) =>
    api.send<ReviewDetail>("POST", `/v1/admin/products/${id}/takedown`, body),
  overrideCategory: (id: string, categoryId: string) =>
    api.send<ReviewDetail>("PUT", `/v1/admin/products/${id}/category`, { categoryId }),

  sellers: (cursor?: string) => api.get<Page<SellerItem>>("/v1/admin/sellers", { cursor }),
  orders: (cursor?: string, search: OrderSearch = {}) =>
    api.get<Page<AdminOrderItem>>("/v1/admin/orders", { cursor, ...search }),
  orderDetail: (id: string) => api.get<AdminOrderDetail>(`/v1/admin/orders/${id}`),
  anomalies: (type?: TrackingAnomalyType) => api.get<TrackingAnomalyItem[]>("/v1/admin/orders/anomalies", { type }),

  users: (q: string, cursor?: string) =>
    api.get<Page<AdminUserDto>>("/v1/admin/users", { q, cursor }).then((p) => ({ ...p, items: p.items.map(toUser) })),
  /** One atomic call: the server swaps the primary role in a single transaction (no two-role state on partial failure). */
  setRole: (id: string, next: Role, reason?: string) =>
    api.send<void>("PUT", `/v1/admin/users/${id}/role`, reason === undefined ? { role: next } : { role: next, reason }),
  setStatus: (id: string, status: "ACTIVE" | "LOCKED") => api.send<void>("PATCH", `/v1/admin/users/${id}/status`, { status }),

  audit: (filter: { actor?: string; action?: string; from?: string; to?: string }, cursor?: string) =>
    api.get<Page<AuditEntry>>("/v1/admin/audit-logs", {
      actorId: filter.actor,
      action: filter.action,
      from: toIso(filter.from),
      to: toIso(filter.to),
      cursor,
    }),

  payouts: (status: PayoutStatus) => api.get<Payout[]>("/v1/admin/payouts", { status }),
  /** Idempotency key is the payout id (server-side); approve/reject are plain POSTs. */
  approvePayout: (id: string, stepUpToken?: string) =>
    api.send<Payout>("POST", `/v1/admin/payouts/${id}/approve`, undefined, stepUpHeaders(stepUpToken)),
  /** Exchanges a TOTP code for a 5 min step-up token (POST /v1/auth/step-up). */
  stepUp: (code: string) => api.send<StepUpIssued>("POST", "/v1/auth/step-up", { code }),
  rejectPayout: (id: string) => api.send<Payout>("POST", `/v1/admin/payouts/${id}/reject`),
  feeCommission: () => api.get<FeeVersion[]>("/v1/admin/fee-policies/commission"),
  changeCommissionFee: (body: { categoryId: number | null; rateBp: number; effectiveFrom?: string | undefined }) =>
    api.send<FeeChangeResult>("POST", "/v1/admin/fee-policies/commission", body),
  feePaymentMethods: () => api.get<PaymentFee[]>("/v1/admin/fee-policies/payment-methods"),
  changePaymentFee: (body: { method: PaymentFeeMethod; rateBp: number; effectiveFrom?: string | undefined }) =>
    api.send<FeeChangeResult>("POST", "/v1/admin/fee-policies/payment-methods", body),
  proposePayoutBatch: () => api.send<{ batchId: string; proposed: number }>("POST", "/v1/admin/payouts/batches"),
  reconciliation: (date?: string) => api.get<ReconciliationReport>("/v1/admin/settlement/reconciliation", { date }),
  refundLookup: (orderId: string, overseasOnly: boolean) =>
    api.get<PaymentRefunds[]>("/v1/admin/refunds", { orderId, overseasOnly: String(overseasOnly) }),
  resendCertificate: (paymentId: string) =>
    api.send<void>("POST", `/v1/admin/refunds/${paymentId}/resend-certificate`),
  virtualAccounts: (status: string) => api.get<VirtualAccountRow[]>("/v1/admin/payments/virtual-accounts", { status }),
  paymentExceptions: (status: string) => api.get<PaymentExceptionRow[]>("/v1/admin/payments/exceptions", { status }),
  refundException: (id: string, body: ExceptionRefundBody, stepUpToken?: string) =>
    api.send<void>("POST", `/v1/admin/payments/exceptions/${id}/refund`, body, stepUpHeaders(stepUpToken)),
  weeklyStatement: (date?: string) => api.get<WeeklyStatement>("/v1/admin/settlement/weekly", { date }),
  /** Overseas card help request: the PG cancel record is read once 10 business days have passed. */
  refundHelpCheck: (paymentId: string) =>
    api.send<PgCancelCheck>("POST", `/v1/admin/refunds/${paymentId}/help-check`),
  sellerStatements: (date?: string) =>
    api.get<SellerWeeklyStatement[]>("/v1/admin/settlement/weekly/statements", { date }),
  /** Creates the statements of the week containing date; idempotent. */
  issueStatements: (date?: string) =>
    api.send<SellerWeeklyStatement[]>("POST", `/v1/admin/settlement/weekly/statements${dateQuery(date)}`),
  requestStatementPayout: (id: string) =>
    api.send<SellerWeeklyStatement>("POST", `/v1/admin/settlement/weekly/statements/${id}/payout`),
  communityReports: () => api.get<ReportedPost[]>("/v1/admin/community/reports"),
  hideCommunityPost: (postId: string) => api.send<void>("POST", `/v1/admin/community/posts/${postId}/hide`),
  deleteCommunityPost: (postId: string) => api.send<void>("POST", `/v1/admin/community/posts/${postId}/delete`),

  settings: () => api.get<SettingItem[]>("/v1/admin/settings"),
  saveSetting: (key: string, value: string, stepUpToken?: string) =>
    api.send<SaveSettingResult>("PUT", `/v1/admin/settings/${key}`, { value }, stepUpHeaders(stepUpToken)),
});

export type AdminApi = ReturnType<typeof createAdminApi>;
