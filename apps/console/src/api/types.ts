import type { Role } from "../auth/policy";

// Hand-written until packages/api generates console endpoints (openapi.yaml is still a skeleton).
export interface Me {
  id: string;
  displayName: string;
  role: Role;
  mfaEnrolled: boolean;
}

export type Lang = string;
export type ListingStatus = "PENDING_REVIEW" | "LIVE" | "REJECTED" | "TAKEN_DOWN";
export type KycStatus = "NONE" | "L1" | "PENDING_L2" | "L2_APPROVED" | "L2_REJECTED";

export interface ReviewItem {
  id: string;
  title: string;
  shopName: string;
  priceKrw: number;
  status: ListingStatus;
  submittedAt: string;
  updatedAt: string;
}

export interface ReviewDetail extends ReviewItem {
  description: string;
  images: string[];
  sourceLocale: Lang;
}

export interface SellerItem {
  id: string;
  shopName: string;
  kyc: KycStatus;
  createdAt: string;
}

export interface OrderItem {
  id: string;
  buyerName: string;
  totalKrw: number;
  status: string;
  placedAt: string;
}

export interface CampaignItem {
  id: string;
  title: string;
  status: "DRAFT" | "ACTIVE" | "ENDED";
  budgetKrw: number;
  startsAt: string;
  endsAt: string;
}

export interface CampaignDraft {
  title: string;
  budgetKrw: number;
  startsAt: string;
  endsAt: string;
  html: string;
}

export interface AdminUser {
  id: string;
  displayName: string;
  phone: string;
  role: Role;
  status: "ACTIVE" | "SUSPENDED";
}

export interface SettingItem {
  key: string;
  value: string;
  critical: boolean;
}

export interface AuditEntry {
  id: string;
  actorId: string | null;
  action: string;
  target: string;
  createdAt: string;
  detail: unknown;
}

export interface KpiSummary {
  pendingProducts: number;
  liveProducts: number;
  pendingSellers: number;
  activeUsers: number;
}

export interface Page<T> {
  items: T[];
  nextCursor: string | null;
}

export interface PasskeyRequestJson {
  challenge: string;
  rpId?: string;
  timeout?: number;
  userVerification?: UserVerificationRequirement;
  allowCredentials?: { id: string; type: "public-key" }[];
}

export interface LoginChallenge {
  challengeId: string;
  /** Null when the account has no passkey enrolled. */
  passkey: PasskeyRequestJson | null;
  totpAllowed: boolean;
}
