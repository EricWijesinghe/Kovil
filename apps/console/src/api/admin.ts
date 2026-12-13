import type { ApiClient } from "./client";
import { setAccessToken } from "../auth/staffToken";
import { primaryRole, type Role } from "../auth/policy";
import type { ProductTakedownReason } from "../ops/productDeleteRules";
import { stepUpHeaders, type StepUpIssued } from "../auth/stepUp";
import type {
  AdminDashboard, AdminMeDto, AdminUser, AdminUserDto, AuditEntry, ChangeRequest, LoginChallenge,
  AdminOrderDetail, AdminOrderItem, ExceptionRefundBody, Me, PgCancelCheck, Page, PaymentExceptionRow, PaymentRefunds, Payout, VirtualAccountRow, PayoutStatus, ReconciliationReport, WeeklyStatement, ReviewDetail, ReviewItem, SellerItem, SettingItem,
  PasskeyRegistrationOptions, RecoveryCodes, StaffSession, TotpSetup,
  TrackingAnomalyItem, TrackingAnomalyType,
  FeeChangeResult, FeeVersion, PaymentFee, PaymentFeeMethod, PgContractRate, ReviewTabCounts, SellerCounts, SellerStatusFilter,
} from "./types";

/** Order search filters; empty values are dropped from the query string. */
export type OrderSearch = {
  orderNo?: string;
  trackingNo?: string;
  sellerId?: string;
  /** Buyer public id (member search). */
  buyerId?: string;
};

const toMe = (m: AdminMeDto): Me => ({ id: m.id, displayName: m.displayName, role: primaryRole(m.roles ?? []), mfaEnrolled: m.mfaEnrolled });
const toUser = (u: AdminUserDto): AdminUser => ({
  id: u.id,
  displayName: u.displayName,
  phoneMasked: u.phoneMasked,
  emailMasked: u.emailMasked ?? null,
  role: primaryRole(u.roles ?? []),
  status: u.status,
  twoFactorEnabled: u.twoFactorEnabled ?? false,
  lastAction: u.lastAction ?? null,
  lastActionAt: u.lastActionAt ?? null,
  staffPreset: primaryRole(u.roles ?? []) === "STAFF" ? (u.staffPreset ?? null) : null,
});
const toIso = (date: string | undefined): string | undefined => (date ? new Date(date).toISOString() : undefined);

/** Critical keys answer 202 with a ChangeRequest; non-critical answer 200 with a SystemSetting. */
export type SaveSettingResult = SettingItem | ChangeRequest;
export const isChangeRequest = (r: SaveSettingResult): r is ChangeRequest => "applicableAt" in r;

/** Keeps the access token in memory; the refresh token already sits in the HttpOnly cookie. */
const adopt = (session: StaffSession): StaffSession => {
  setAccessToken(session.accessToken);
  return session;
};

export const createAdminApi = (api: ApiClient) => ({
  me: () => api.get<AdminMeDto>("/v1/admin/me").then(toMe),
  challenge: (email: string, turnstileToken: string) =>
    api.send<LoginChallenge>("POST", "/v1/admin/auth/challenge", { email, turnstileToken }),
  passkeyVerify: (challengeId: string, credential: unknown) =>
    api.send<StaffSession>("POST", "/v1/admin/auth/passkey", { challengeId, credential }).then(adopt),
  totpVerify: (challengeId: string, code: string) =>
    api.send<StaffSession>("POST", "/v1/admin/auth/totp", { challengeId, code }).then(adopt),
  logout: () => api.send<void>("POST", "/v1/admin/auth/logout").finally(() => setAccessToken(null)),
  dashboard: () => api.get<AdminDashboard>("/v1/admin/dashboard"),

  /** Authenticator enrollment: setup returns the QR URI; confirm activates it and returns recovery codes once. */
  totpSetup: () => api.send<TotpSetup>("POST", "/v1/admin/mfa/totp/setup"),
  totpConfirm: (code: string) => api.send<RecoveryCodes>("POST", "/v1/admin/mfa/totp/confirm", { code }),
  passkeyOptions: () => api.send<PasskeyRegistrationOptions>("POST", "/v1/auth/passkeys/options"),
  passkeyRegister: (challengeId: string, credential: unknown) =>
    api.send<void>("POST", "/v1/auth/passkeys", { challengeId, credential }),

  /** `day` (YYYY-MM-DD, Asia/Seoul) switches to the registered-that-day list; `edited` to the edited-that-day list. */
  reviewQueue: (cursor?: string, day?: string, edited?: boolean, filters: { category?: string; seller?: string } = {}) =>
    api.get<Page<ReviewItem>>("/v1/admin/products/review", { cursor, day, edited: edited ? "true" : undefined, ...filters }),
  /** Category tree (public catalog endpoint) for the a-today 카테고리 filter. */
  categories: () => api.get<{ items: { id: string; slug: string; name: string }[] }>("/v1/categories", { lang: "ko" }),
  reviewDetail: (id: string) => api.get<ReviewDetail>(`/v1/admin/products/${id}`),
  reviewCounts: (day?: string) => api.get<ReviewTabCounts>("/v1/admin/products/review/counts", { day }),
  /** `version` is the optimistic-lock token from the review row (updatedAt-based); stale = 409 VERSION_CONFLICT. */
  approve: (id: string, version: string) => api.send<void>("POST", `/v1/admin/products/${id}/approve`, { version }),
  reject: (id: string, reason: string) => api.send<void>("POST", `/v1/admin/products/${id}/reject`, { reason }),
  /** Removes a product from sale at once with a coded reason; the seller is notified. OTHER needs a memo (server 400 otherwise). */
  takedownProduct: (id: string, body: { reason: ProductTakedownReason; memo?: string | undefined }) =>
    api.send<ReviewDetail>("POST", `/v1/admin/products/${id}/takedown`, body),
  overrideCategory: (id: string, categoryId: string) =>
    api.send<ReviewDetail>("PUT", `/v1/admin/products/${id}/category`, { categoryId }),

  sellers: (cursor?: string, status?: SellerStatusFilter) => api.get<Page<SellerItem>>("/v1/admin/sellers", { cursor, status }),
  sellerCounts: () => api.get<SellerCounts>("/v1/admin/sellers/counts"),
  orders: (cursor?: string, search: OrderSearch = {}) =>
    api.get<Page<AdminOrderItem>>("/v1/admin/orders", { cursor, ...search }),
  orderDetail: (id: string) => api.get<AdminOrderDetail>(`/v1/admin/orders/${id}`),
  anomalies: (type?: TrackingAnomalyType) => api.get<TrackingAnomalyItem[]>("/v1/admin/orders/anomalies", { type }),
  anomalyCounts: () => api.get<Record<TrackingAnomalyType, number>>("/v1/admin/orders/anomalies/counts"),
  orderPayments: (orderId: string) => api.get<PaymentRefunds[]>(`/v1/admin/orders/${orderId}/payments`),

  users: (q: string, cursor?: string) =>
    api.get<Page<AdminUserDto>>("/v1/admin/users", { q, cursor }).then((p) => ({ ...p, items: p.items.map(toUser) })),
  /** One atomic call: the server swaps the primary role in a single transaction (no two-role state on partial failure). */
  setRole: (id: string, next: Role, reason?: string, staffPreset?: "REVIEW" | "CS") =>
    api.send<void>("PUT", `/v1/admin/users/${id}/role`, {
      role: next,
      staffPreset: next === "STAFF" ? (staffPreset ?? null) : null,
      ...(reason === undefined ? {} : { reason }),
    }),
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
  changeCommissionFee: (body: { categoryId: number | null; rateBp: number; effectiveFrom?: string | undefined }, stepUpToken?: string) =>
    api.send<FeeChangeResult>("POST", "/v1/admin/fee-policies/commission", body, stepUpHeaders(stepUpToken)),
  feePaymentMethods: () => api.get<PaymentFee[]>("/v1/admin/fee-policies/payment-methods"),
  feePgContractRate: () => api.get<PgContractRate>("/v1/admin/fee-policies/pg-contract-rate"),
  changePaymentFee: (body: { method: PaymentFeeMethod; rateBp: number; effectiveFrom?: string | undefined }, stepUpToken?: string) =>
    api.send<FeeChangeResult>("POST", "/v1/admin/fee-policies/payment-methods", body, stepUpHeaders(stepUpToken)),
  proposePayoutBatch: () => api.send<{ batchId: string; proposed: number }>("POST", "/v1/admin/payouts/batches"),
  reconciliation: (date?: string) => api.get<ReconciliationReport>("/v1/admin/settlement/reconciliation", { date }),
  refundLookup: (orderId: string, overseasOnly: boolean) =>
    api.get<PaymentRefunds[]>("/v1/admin/refunds", { orderId, overseasOnly: String(overseasOnly) }),
  resendCertificate: (paymentId: string) =>
    api.send<void>("POST", `/v1/admin/refunds/${paymentId}/resend-certificate`),
  pgCancelCheck: (paymentId: string) => api.get<PgCancelCheck>(`/v1/admin/refunds/${paymentId}/pg-check`),
  virtualAccounts: (status: string) => api.get<VirtualAccountRow[]>("/v1/admin/payments/virtual-accounts", { status }),
  paymentExceptions: (status: string) => api.get<PaymentExceptionRow[]>("/v1/admin/payments/exceptions", { status }),
  refundException: (id: string, body: ExceptionRefundBody, stepUpToken?: string) =>
    api.send<void>("POST", `/v1/admin/payments/exceptions/${id}/refund`, body, stepUpHeaders(stepUpToken)),
  weeklyStatement: (date?: string) => api.get<WeeklyStatement>("/v1/admin/settlement/weekly", { date }),
  saveWeeklyStatement: (date: string) =>
    api.send<WeeklyStatement>("POST", `/v1/admin/settlement/weekly?date=${encodeURIComponent(date)}`),
  proposeWeeklyPayout: (weekStart: string) =>
    api.send<{ batchId: string; proposed: number }>("POST", `/v1/admin/settlement/weekly/${weekStart}/payout-batch`),

  settings: () => api.get<SettingItem[]>("/v1/admin/settings"),
  saveSetting: (key: string, value: string, stepUpToken?: string) =>
    api.send<SaveSettingResult>("PUT", `/v1/admin/settings/${key}`, { value }, stepUpHeaders(stepUpToken)),
});

export type AdminApi = ReturnType<typeof createAdminApi>;
