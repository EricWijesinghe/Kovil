import type { ApiClient } from "./client";

// Shapes follow apps/console/src/api (admin.ts, ops.ts) and packages/api/openapi.yaml.
export interface Page<T> {
  items: T[];
  nextCursor: string | null;
}

export type ListingStatus = "PENDING_REVIEW" | "LIVE" | "REJECTED" | "TAKEN_DOWN";

export interface ReviewItem {
  id: string;
  title: string;
  shopName: string;
  priceKrw: number;
  status: ListingStatus;
  submittedAt: string;
  updatedAt: string;
  thumbnailUrl: string | null;
  categoryName: string | null;
  sourceLocale: string;
}

export interface ReviewDetail extends ReviewItem {
  description: string;
  images: string[];
}

export const TAKEDOWN_REASONS = [
  "FALSE_CLAIM",
  "MISSING_LABEL",
  "PROHIBITED_ITEM",
  "IMAGE_THEFT",
  "PRICING_ERROR",
  "OTHER",
] as const;
export type TakedownReason = (typeof TAKEDOWN_REASONS)[number];

export type ApplicationStatus = "REQUESTED" | "VERIFYING" | "APPROVED" | "REJECTED";

export interface KycSummary {
  level: "L0" | "L1" | "L2";
  bizRegNoMasked: string;
  salesRegNo: string | null;
  documents: { type: string; status: string }[];
}

export interface SellerApplication {
  id: string;
  status: ApplicationStatus;
  reviewNote: string | null;
  submittedAt: string;
  updatedAt: string;
  kyc: KycSummary;
  /** Present once the shop-name change lands (console PR #766); optional until then. */
  shopName?: string | null;
}

export interface AdminOrderItem {
  id: string;
  orderNo: string;
  status: string;
  totalKrw: number;
  buyerId: string;
  sellerCount: number;
  createdAt: string;
}

export type TrackingAnomalyType =
  "MISSING_ENTRY" | "NOT_COLLECTED_48H" | "DELIVERED_NO_COLLECTION" | "DUPLICATE_TRACKING";
export const ANOMALY_TYPES: readonly TrackingAnomalyType[] = [
  "MISSING_ENTRY",
  "NOT_COLLECTED_48H",
  "DELIVERED_NO_COLLECTION",
  "DUPLICATE_TRACKING",
];

export interface TrackingAnomalyItem {
  sellerOrderId: string;
  orderNo: string;
  sellerId: number;
  sellerPublicId: string | null;
  status: string;
  trackingNo: string | null;
  type: TrackingAnomalyType;
  since: string | null;
}

export interface AdminOrderDetail {
  id: string;
  orderNo: string;
  status: string;
  itemsKrw: number;
  discountKrw: number;
  shippingKrw: number;
  totalKrw: number;
  buyerId: string | null;
  createdAt: string;
  paidAt: string | null;
  sellers: {
    id: string;
    sellerId: number;
    status: string;
    carrierCode: string | null;
    trackingNo: string | null;
    shippedAt: string | null;
  }[];
  payments: {
    paymentId: string;
    method: string;
    amountKrw: number;
    approvedAt: string | null;
    status: string;
    cardBrand: string | null;
    cardLast4: string | null;
  }[];
  history: { status: string; at: string }[];
}

export type OrderSearch = { orderNo?: string; trackingNo?: string; sellerId?: string; buyerId?: string };

export const createOpsApi = (api: ApiClient) => ({
  /** `day` (YYYY-MM-DD, KST) lists products registered that day; `edited` lists those edited that day. */
  reviewQueue: (day: string, edited: boolean, cursor?: string) =>
    api.get<Page<ReviewItem>>("/v1/admin/products/review", {
      cursor,
      day,
      edited: edited ? "true" : undefined,
    }),
  reviewDetail: (id: string) => api.get<ReviewDetail>(`/v1/admin/products/${encodeURIComponent(id)}`),
  approveProduct: (id: string, version: string) =>
    api.send<void>("POST", `/v1/admin/products/${encodeURIComponent(id)}/approve`, { version }),
  rejectProduct: (id: string, reason: string) =>
    api.send<void>("POST", `/v1/admin/products/${encodeURIComponent(id)}/reject`, { reason }),
  takedownProduct: (id: string, reason: TakedownReason, memo?: string) =>
    api.send<ReviewDetail>(
      "POST",
      `/v1/admin/products/${encodeURIComponent(id)}/takedown`,
      memo ? { reason, memo } : { reason },
    ),

  sellerApplications: (cursor?: string) =>
    api.get<Page<SellerApplication>>("/v1/admin/seller-applications", { cursor }),
  approveApplication: (id: string) =>
    api.send<SellerApplication>("POST", `/v1/admin/seller-applications/${encodeURIComponent(id)}/approve`),
  rejectApplication: (id: string, reason: string) =>
    api.send<SellerApplication>("POST", `/v1/admin/seller-applications/${encodeURIComponent(id)}/reject`, {
      reason,
    }),

  orders: (search: OrderSearch, cursor?: string) =>
    api.get<Page<AdminOrderItem>>("/v1/admin/orders", { cursor, ...search }),
  orderDetail: (id: string) => api.get<AdminOrderDetail>(`/v1/admin/orders/${encodeURIComponent(id)}`),
  anomalies: (type: TrackingAnomalyType) =>
    api.get<TrackingAnomalyItem[]>("/v1/admin/orders/anomalies", { type }),
  anomalyCounts: () =>
    api.get<Partial<Record<TrackingAnomalyType, number>>>("/v1/admin/orders/anomalies/counts"),
});

export type OpsApi = ReturnType<typeof createOpsApi>;
