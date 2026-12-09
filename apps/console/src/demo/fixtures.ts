import type { AdminMeDto, AdminOrderItem, AdminUserDto, AuditEntry, KpiSummary, Page, Payout, ReconciliationReport, ReviewDetail, ReviewItem, SellerItem, SettingItem } from "../api/types";
import type { CampaignView, CreativeSummary, VariantResult } from "../api/ads";
import type { BodyBlock, PageItem } from "../api/cms";
import type { FeatureFlag } from "../api/flags";
import type { CouponView } from "../api/promo";
import type { ReviewView } from "../api/fraud";
import type { FunnelReport } from "../api/analytics";
import type { ReturnView } from "../api/returns";
import type { ReportView, SellerApplication, SellerKycDetail, SellerQualityMetrics } from "../api/ops";
import type { ReconBreak } from "../screens/ReconBreaks";
import type { MediaItem } from "../api/media";
import type { ReportView as TrustReportView, SanctionView, TakedownView } from "../api/trust";
import type { RevealedContact, SupportUserView, UserSearchHit } from "../api/userLookup";

// Demo fixtures for VITE_DEMO builds only (never shipped to production). Fixed dates keep screenshots stable.
const at = (day: number, hm: string) => `2026-12-${String(day).padStart(2, "0")}T${hm}:00+09:00`;

/** Placeholder artwork as a data URI, so no network is needed. */
const swatch = (hue: number, label: string): string => {
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" width="640" height="480"><defs><linearGradient id="g" x1="0" x2="1" y1="0" y2="1">` +
    `<stop offset="0" stop-color="hsl(${hue} 70% 64%)"/><stop offset="1" stop-color="hsl(${(hue + 40) % 360} 60% 30%)"/>` +
    `</linearGradient></defs><rect width="640" height="480" fill="url(#g)"/><text x="40" y="436" font-family="sans-serif" ` +
    `font-size="30" fill="#fff" fill-opacity=".9">${label}</text></svg>`;
  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
};

const page = <T>(items: T[]): Page<T> => ({ items, nextCursor: null });

export const DEMO_ME: Record<"STAFF" | "ADMIN" | "DEVELOPER", AdminMeDto> = {
  STAFF: { id: "u-staff", displayName: "Min-ji Park", roles: ["STAFF"], mfaEnrolled: true },
  ADMIN: { id: "u-admin", displayName: "Ho-seok Lee", roles: ["ADMIN"], mfaEnrolled: true },
  DEVELOPER: { id: "u-dev", displayName: "Eun-a Choi", roles: ["DEVELOPER"], mfaEnrolled: true },
};

export const KPIS: KpiSummary = { pendingProducts: 38, liveProducts: 1284, pendingSellers: 6, activeUsers: 9412 };

const REVIEW_ITEMS: ReviewItem[] = [
  { id: "p-1041", title: "Hanji lantern, natural mulberry paper", shopName: "Sarang Studio", priceKrw: 42000, status: "PENDING_REVIEW", submittedAt: at(8, "08:12"), updatedAt: at(8, "08:12"), sizeConversions: [] },
  { id: "p-1040", title: "Linen tea towel set (3 pcs)", shopName: "Haneul Textile", priceKrw: 18500, status: "PENDING_REVIEW", submittedAt: at(8, "07:48"), updatedAt: at(8, "07:48"), sizeConversions: [] },
  { id: "p-1038", title: "Celadon bud vase, hand-thrown", shopName: "Gangjin Clay", priceKrw: 56000, status: "PENDING_REVIEW", submittedAt: at(7, "22:40"), updatedAt: at(8, "06:02"), sizeConversions: [] },
  { id: "p-1036", title: "Brass chopsticks in cotton pouch", shopName: "Mori Metal", priceKrw: 24000, status: "PENDING_REVIEW", submittedAt: at(7, "19:05"), updatedAt: at(7, "19:05"), sizeConversions: [] },
];

export const REVIEW_PAGE = page(REVIEW_ITEMS);

/** Registered-today list: first item carries a KR 55 size conversion. */
export const REGISTERED_PAGE = page(REVIEW_ITEMS.map((item, i) => (i === 0 ? { ...item, sizeConversions: [{ kr: "55", us: "4", eu: "34", uk: "6", jp: "7" }] } : item)));

export const REVIEW_DETAIL: ReviewDetail = {
  ...REVIEW_ITEMS[0]!,
  description: "Hand-cut mulberry paper over a bamboo frame. Ships flat, assembles in two minutes.",
  images: [swatch(28, "Hanji lantern"), swatch(200, "Detail")],
  sourceLocale: "en",
  categorySuggestion: null,
};

// Fraud review queue returns a bare array (ReviewView[]); timestamps are relative so the list reads as live.
const FRAUD_NOW = Date.now();
export const FRAUD_REVIEWS: ReviewView[] = [
  { id: "fr-1", assessmentId: "fa-1", orderId: "KV-251208-8210", riskScore: 72, action: "REVIEW", status: "OPEN", createdAt: new Date(FRAUD_NOW - 3_600_000).toISOString(), decidedAt: null },
  { id: "fr-2", assessmentId: "fa-2", orderId: "KV-251208-8204", riskScore: 88, action: "BLOCK", status: "OPEN", createdAt: new Date(FRAUD_NOW - 7_200_000).toISOString(), decidedAt: null },
  { id: "fr-3", assessmentId: "fa-3", orderId: "KV-251207-8197", riskScore: 41, action: "REVIEW", status: "APPROVED", createdAt: new Date(FRAUD_NOW - 86_400_000).toISOString(), decidedAt: new Date(FRAUD_NOW - 80_000_000).toISOString() },
];

export const SELLERS: SellerItem[] = [
  { id: "s-12", shopName: "Sarang Studio", kyc: "L2_APPROVED", createdAt: at(1, "10:00") },
  { id: "s-14", shopName: "Haneul Textile", kyc: "PENDING_L2", createdAt: at(5, "14:22") },
  { id: "s-15", shopName: "Gangjin Clay", kyc: "L1", createdAt: at(6, "09:10") },
];

export const ORDERS: AdminOrderItem[] = [
  { id: "o-88210", orderNo: "KV-251208-8210", status: "PAID", totalKrw: 84000, buyerId: "b-3381", sellerCount: 2, createdAt: at(8, "09:02") },
  { id: "o-88209", orderNo: "KV-251208-8209", status: "PENDING_PAYMENT", totalKrw: 18500, buyerId: "b-1102", sellerCount: 1, createdAt: at(8, "08:57") },
  { id: "o-88204", orderNo: "KV-251208-8204", status: "SHIPPED", totalKrw: 126000, buyerId: "b-9921", sellerCount: 3, createdAt: at(8, "08:31") },
  { id: "o-88197", orderNo: "KV-251207-8197", status: "CANCELLED", totalKrw: 56000, buyerId: "b-4450", sellerCount: 1, createdAt: at(7, "23:14") },
];

export const USERS: AdminUserDto[] = [
  { id: "u-101", displayName: "Seo-yeon Kim", phoneMasked: "010-****-2291", roles: ["CUSTOMER"], status: "ACTIVE" },
  { id: "u-staff", displayName: "Min-ji Park", phoneMasked: "010-****-0077", roles: ["STAFF"], status: "ACTIVE" },
  { id: "u-118", displayName: "Jae-won Han", phoneMasked: null, roles: ["SELLER"], status: "LOCKED" },
];

export const AUDIT: AuditEntry[] = [
  { id: "a-1", occurredAt: at(8, "09:01"), actorId: "u-staff", actorRole: "STAFF", action: "PRODUCT_APPROVED", targetType: "product", targetId: "p-1039", requestId: "req-7f21", before: { status: "PENDING_REVIEW" }, after: { status: "LIVE" } },
  { id: "a-2", occurredAt: at(8, "08:44"), actorId: "u-admin", actorRole: "ADMIN", action: "PAYOUT_APPROVED", targetType: "payout", targetId: "py-553", requestId: "req-7f0e", before: null, after: { status: "APPROVED" } },
];

export const SETTINGS: SettingItem[] = [
  { key: "checkout.max_cart_lines", value: 40, critical: false, updatedAt: at(4, "11:00") },
  { key: "review.auto_hold_rating", value: 2, critical: false, updatedAt: at(3, "16:30") },
  { key: "payments.kill_switch", value: false, critical: true, updatedAt: at(1, "09:00") },
];

export const PAYOUTS: Payout[] = [
  { id: "py-553", sellerId: "s-12", amountKrw: 1284000, status: "PROPOSED", proposedBy: 1, approvedBy: null, proposedAt: at(8, "06:00"), decidedAt: null },
  { id: "py-552", sellerId: "s-14", amountKrw: 418500, status: "PROPOSED", proposedBy: 1, approvedBy: null, proposedAt: at(8, "06:00"), decidedAt: null },
  { id: "py-549", sellerId: "s-15", amountKrw: 96200, status: "SENT", proposedBy: 1, approvedBy: 2, proposedAt: at(7, "06:00"), decidedAt: at(7, "07:10") },
];

export const RECON: ReconciliationReport = {
  date: "2026-12-07",
  journals: [
    { eventType: "PAYMENT_CAPTURED", journals: 412, pgClearingKrw: 18340000 },
    { eventType: "REFUND_ISSUED", journals: 9, pgClearingKrw: -402000 },
  ],
  unbalancedJournals: 0,
  paymentsKrw: 17938000,
  pgClearingPostedKrw: 17938000,
};

export const RECON_BREAKS: ReconBreak[] = [
  { id: "rb-31", businessDay: "2026-12-06", kind: "PG_SETTLEMENT", ledgerKrw: 512000, providerKrw: 511000, deltaKrw: -1000, status: "OPEN", detectedAt: at(7, "03:20") },
];

export const RETURNS: ReturnView[] = [
  { id: "rt-204", orderId: "o-88150", sellerOrderId: "so-1", orderLineId: "ol-1", kind: "RETURN", reasonCode: "SIZE_MISMATCH", qty: 1, status: "REQUESTED", refundAmountKrw: null, replacementLineId: null, pickupCarrier: null, pickupTrackingNo: null, requestedAt: at(8, "07:30") },
  { id: "rt-201", orderId: "o-88111", sellerOrderId: "so-4", orderLineId: "ol-9", kind: "EXCHANGE", reasonCode: "DEFECTIVE", qty: 1, status: "PICKUP_SCHEDULED", refundAmountKrw: null, replacementLineId: null, pickupCarrier: "CJ_LOGISTICS", pickupTrackingNo: "6312-0098-22", requestedAt: at(6, "18:10") },
];

const FUNNEL_STEPS: FunnelReport["steps"] = [
  { eventType: "PRODUCT_VIEW", events: 48210, sessions: 17420 },
  { eventType: "ADD_TO_CART", events: 6120, sessions: 4310 },
  { eventType: "CHECKOUT_START", events: 2480, sessions: 1902 },
  { eventType: "PURCHASE", events: 1126, sessions: 1011 },
];

export const FUNNEL: FunnelReport = {
  from: "2026-12-01",
  to: "2026-12-07",
  steps: [...FUNNEL_STEPS],
  ops: [
    { day: "2026-12-05", placed: 164, paid: 151, cancelled: 4, paidGmvKrw: 12880000 },
    { day: "2026-12-06", placed: 182, paid: 170, cancelled: 3, paidGmvKrw: 14120000 },
    { day: "2026-12-07", placed: 198, paid: 186, cancelled: 6, paidGmvKrw: 15630000 },
  ],
};

export const CAMPAIGNS: CampaignView[] = [
  { id: "c-310", name: "Winter gift edit (home)", ownerType: "STAFF", ownerId: "u-staff", partnerId: null, pricingModel: "CPC", bidKrw: 180, cpaCapKrw: null, budgetKrw: 4000000, spentKrw: 2810000, pacing: "EVEN", startAt: at(1, "00:00"), endAt: at(31, "23:59"), status: "ACTIVE" },
  { id: "c-308", name: "Hanji launch banner", ownerType: "SELLER", ownerId: "s-12", partnerId: null, pricingModel: "FIXED", bidKrw: 900000, cpaCapKrw: null, budgetKrw: 900000, spentKrw: 900000, pacing: "ASAP", startAt: at(2, "00:00"), endAt: at(5, "23:59"), status: "ENDED" },
  { id: "c-312", name: "Textile spotlight", ownerType: "PARTNER", ownerId: "pt-4", partnerId: "pt-4", pricingModel: "CPA", bidKrw: 0, cpaCapKrw: 6000, budgetKrw: 2400000, spentKrw: 0, pacing: "EVEN", startAt: at(10, "00:00"), endAt: at(20, "23:59"), status: "DRAFT" },
];

export const CREATIVES: CreativeSummary[] = [
  { id: "cr-1", kind: "BLOCK", variant: "A", locale: "ko", review: "APPROVED", impressions: 58210, clicks: 1904, payload: { headline: "겨울 선물, 손으로 빚은 것들", cta: "둘러보기", imageUrl: swatch(28, "A"), ctaUrl: "/ko/products" } },
  { id: "cr-2", kind: "BLOCK", variant: "B", locale: "ko", review: "REVIEW", impressions: 21040, clicks: 655, payload: { headline: "오늘만 무료배송", cta: "지금 보기", imageUrl: swatch(200, "B"), ctaUrl: "/ko/sell" } },
];

export const VARIANTS: VariantResult[] = [
  { variant: "A", impressions: 58210, clicks: 1904, conversions: 96, spendKrw: 342720, ctr: 0.0327, cvr: 0.0504 },
  { variant: "B", impressions: 21040, clicks: 655, conversions: 24, spendKrw: 117900, ctr: 0.0311, cvr: 0.0366 },
];

const BLOCKS: BodyBlock[] = [
  { type: "heading", text: "Winter gift edit" },
  { type: "paragraph", text: "Hand-made pieces from the studios we vetted this season." },
  { type: "link", href: "/ko/products?collection=winter", label: "Shop the edit" },
];

export const PAGES: PageItem[] = [
  { id: "pg-21", kind: "landing", slug: "winter-gift-edit", title: { en: "Winter gift edit", ko: "겨울 선물 에디트" }, body: { en: BLOCKS, ko: BLOCKS }, status: "PUBLISHED" },
  { id: "pg-22", kind: "blog", slug: "how-we-vet-studios", title: { en: "How we vet studios" }, body: { en: BLOCKS }, seoMeta: { description: "KYC and quality checks" }, status: "DRAFT" },
  { id: "pg-19", kind: "news", slug: "store-hours-holiday", title: { en: "Holiday store hours" }, body: { en: BLOCKS }, status: "ARCHIVED" },
];

export const FLAGS: FeatureFlag[] = [
  { key: "checkout.v2", enabled: true, rolloutPct: 40, targetRoles: [], targetLocales: ["ko", "en"], killSwitch: false, updatedAt: at(7, "12:00"), updatedBy: "u-dev" },
  { key: "search.hybrid", enabled: true, rolloutPct: 10, targetRoles: ["CUSTOMER"], targetLocales: ["ko"], killSwitch: false, updatedAt: at(6, "10:20"), updatedBy: "u-dev" },
  { key: "payments.bnpl", enabled: false, rolloutPct: 0, targetRoles: [], targetLocales: [], killSwitch: true, updatedAt: at(3, "09:45"), updatedBy: null },
];

export const COUPONS: CouponView[] = [
  { id: "cp-7", name: "Welcome 10%", funding: "PLATFORM", sellerUserId: null, kind: "PERCENT", valueKrw: null, percent: 10, capKrw: 5000, minSpendKrw: 30000, startsAt: at(1, "00:00"), endsAt: at(31, "23:59"), perUserLimit: 1, totalQuota: 5000, redeemedCount: 1284, status: "ACTIVE" },
  { id: "cp-9", name: "Sarang Studio 3,000 off", funding: "SELLER", sellerUserId: 12, kind: "FIXED", valueKrw: 3000, percent: null, capKrw: null, minSpendKrw: 25000, startsAt: at(5, "00:00"), endsAt: at(19, "23:59"), perUserLimit: 2, totalQuota: null, redeemedCount: 212, status: "PAUSED" },
];

export const REPORTS: ReportView[] = [
  { id: "rp-88", review: { id: "rv-4410", productId: "p-1002", rating: 1, title: null, body: "Contact me at the shop chat", status: "PUBLISHED" }, reason: "PERSONAL_INFO", detail: "Phone number in review body", status: "OPEN", createdAt: at(8, "06:40") },
];

export const APPLICATIONS: SellerApplication[] = [
  { id: "sa-61", status: "VERIFYING", reviewNote: null, submittedAt: at(7, "11:20"), updatedAt: at(8, "05:50"), kyc: { level: "L1", bizRegNoMasked: "***-**-**482", salesRegNo: null, documents: [{ type: "BUSINESS_REG", status: "UPLOADED" }] } },
];

export const SELLER_KYC: SellerKycDetail = {
  id: "sa-61",
  shopName: "Haneul Textile",
  kyc: { level: "L1", bizRegNoMasked: "***-**-**482", salesRegNo: null, documents: [{ type: "BUSINESS_REG", status: "UPLOADED" }] },
  history: [{ status: "REQUESTED", reviewNote: null, submittedAt: at(7, "11:20"), updatedAt: at(7, "11:20") }],
  userPublicId: "00000000-0000-4000-8000-000000000061",
  contact: "hello@haneul.example",
};

export const SELLER_METRICS: SellerQualityMetrics = {
  soldOutRatePercent: 3.1,
  soldOutLimitPercent: 5,
  soldOutCancels: 1,
  orders: 32,
  claimRatePercent: 1.4,
  claims: 2,
  warningCount: 1,
  warningLimit: 3,
  exposureBlockedUntil: null,
  warnings: [{ kind: "SOLD_OUT_WARNING", createdAt: at(3, "09:00") }],
};

export const GRANTED_PERMISSIONS: Record<"STAFF" | "ADMIN" | "DEVELOPER", string[]> = {
  STAFF: [],
  ADMIN: [],
  DEVELOPER: ["flag:read", "flag:write"],
};

export const DEMO_AUDIT_PAGE: Page<AuditEntry> = page(AUDIT);
export const DEMO_USERS_PAGE: Page<AdminUserDto> = page(USERS);
export const DEMO_ORDERS_PAGE: Page<AdminOrderItem> = page(ORDERS);
export const DEMO_SELLERS_PAGE: Page<SellerItem> = page(SELLERS);
export const DEMO_REPORTS_PAGE: Page<ReportView> = page(REPORTS);
export const DEMO_APPLICATIONS_PAGE: Page<SellerApplication> = page(APPLICATIONS);
export const DEMO_CAMPAIGNS_PAGE: Page<CampaignView> = page(CAMPAIGNS);

const TRUST_ID = (n: number) => `0b9c2e4a-1f3d-4c8e-9a71-5d2e8f0c7a${String(n).padStart(2, "0")}`;

export const TRUST_REPORTS: TrustReportView[] = [
  { id: TRUST_ID(1), targetType: "LISTING", targetId: TRUST_ID(41), reason: "Counterfeit logo", status: "OPEN", createdAt: at(7, "09:12"), decidedAt: null },
  { id: TRUST_ID(2), targetType: "REVIEW", targetId: TRUST_ID(42), reason: "Contact details in review", status: "OPEN", createdAt: at(8, "06:40"), decidedAt: null },
];

export const TRUST_SANCTIONS: SanctionView[] = [
  { id: TRUST_ID(3), userId: TRUST_ID(51), type: "WARNING", status: "ACTIVE", reason: "Repeated off-platform payment requests", issuedAt: at(5, "14:03"), expiresAt: at(12, "23:59"), appealNote: null },
  { id: TRUST_ID(4), userId: TRUST_ID(52), type: "SUSPEND", status: "APPEALED", reason: "Listing spam", issuedAt: at(2, "10:30"), expiresAt: at(16, "23:59"), appealNote: "Seller re-listed after fixing photos" },
];

export const TAKEDOWNS: TakedownView[] = [
  { id: TRUST_ID(5), listingId: TRUST_ID(61), status: "RECEIVED", receivedAt: at(6, "11:20") },
  { id: TRUST_ID(6), listingId: TRUST_ID(62), status: "REMOVED", receivedAt: at(3, "16:45") },
];

const MEDIA_VARIANTS = (hue: number, label: string): MediaItem["variants"] => [
  { name: "THUMB", url: swatch(hue, label), width: 320, height: 240, exifStripped: true },
  { name: "LARGE", url: swatch(hue, label), width: 1280, height: 960, exifStripped: true },
];

export const MEDIA_QUEUE: MediaItem[] = [
  { id: TRUST_ID(7), listingId: TRUST_ID(41), status: "PENDING", uploadedAt: at(7, "08:55"), decidedAt: null, variants: MEDIA_VARIANTS(200, "Linen shirt") },
  { id: TRUST_ID(8), listingId: TRUST_ID(63), status: "PENDING", uploadedAt: at(7, "10:02"), decidedAt: null, variants: [{ name: "THUMB", url: swatch(20, "Tote"), width: 320, height: 240, exifStripped: false }] },
];

export const USER_SEARCH: UserSearchHit[] = [
  { id: "u-101", displayName: "Seo-yeon Kim", phoneMasked: "010-****-2291" },
  { id: "u-118", displayName: "Jae-won Han", phoneMasked: null },
];

export const SUPPORT_VIEW: SupportUserView = {
  id: "u-101",
  displayName: "Seo-yeon Kim",
  phoneMasked: "010-****-2291",
  emailMasked: "s***@example.test",
  roles: ["CUSTOMER"],
  status: "ACTIVE",
  orders: [{ id: "o-5530", status: "DELIVERED", totalKrw: 48000, placedAt: at(4, "12:10") }],
  tickets: [{ id: "t-903", subject: "Size exchange", status: "OPEN", updatedAt: at(7, "09:40") }],
  sanctions: TRUST_SANCTIONS.slice(0, 1),
  consents: [{ purpose: "MARKETING_EMAIL", granted: true, recordedAt: at(1, "00:00") }],
};

export const PII_REVEAL: RevealedContact = { phone: "010-2291-4473", email: "seo.yeon@example.test" };
