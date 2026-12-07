// Placeholder hand-written from packages/api/openapi.yaml v0.2.0 (components.schemas, P1 subset).
// Replace with `pnpm gen` output (openapi-typescript) once the generator runs after install.
// Money is integer KRW; IDs are UUIDv7 strings; dates are RFC 3339 UTC strings.

export type Id = string;
export type Money = number;
export type Lang = string;
export type Role = "DEVELOPER" | "ADMIN" | "STAFF" | "SELLER" | "CUSTOMER";
export type Fit = "slim" | "regular" | "relaxed" | "oversized";
export type ProductStatus = "DRAFT" | "PENDING_REVIEW" | "REJECTED" | "LIVE" | "PAUSED" | "DELISTED" | "TAKEN_DOWN";
export type KycStatus = "NONE" | "L1" | "PENDING_L2" | "L2_APPROVED" | "L2_REJECTED";
export type UserStatus = "ACTIVE" | "LOCKED" | "DELETED";

/** RFC 9457 problem; `code` is the stable machine identifier. */
export interface Problem {
  type: string;
  title: string;
  status: number;
  detail?: string;
  instance?: string;
  code: string;
}

export interface CursorPage<T> {
  items: T[];
  nextCursor: string | null;
}

export interface Me {
  id: Id;
  name: string;
  locale: Lang;
  roles: Role[];
}

export interface Session {
  accessToken: string;
  refreshToken?: string | null;
  me: Me;
}

export interface Variant {
  id: Id;
  size: string;
  color: string;
  stock: number;
}

export interface SizeRow {
  size: string;
  chestCm?: number;
  waistCm?: number;
  lengthCm?: number;
}

export interface SellerIdentity {
  name: string;
  representative: string;
  mailOrderNo: string;
  businessNo: string;
  contact: string;
}

export interface ProductSummary {
  id: Id;
  title: string;
  brand: string;
  priceKrw: Money;
  compareAtKrw?: Money;
  thumbnailUrl: string;
}

export interface ProductDetail {
  id: Id;
  title: string;
  brand: string;
  category: string;
  priceKrw: Money;
  compareAtKrw?: Money;
  fit: Fit;
  originCountry?: string;
  images: string[];
  variants: Variant[];
  sizeChart: SizeRow[];
  seller: SellerIdentity;
}

export interface SellerProduct extends ProductDetail {
  status: ProductStatus;
  reviewNote?: string | null;
  version: string;
  updatedAt: string;
}

export interface SellerProductDraft {
  title: string;
  description?: string;
  brand: string;
  categoryId: Id;
  priceKrw: Money;
  compareAtKrw?: Money;
  fit: Fit;
  originCountry?: string;
  variants: { size: string; color: string; stock: number }[];
  sizeChart?: SizeRow[];
  images?: string[];
}

export interface Category {
  id: Id;
  slug: string;
  name: string;
  icon: string | null;
  children: Category[];
}

export interface AdminMe {
  id: Id;
  displayName: string;
  roles: Role[];
  mfaEnrolled: boolean;
}

export interface AdminUserItem {
  id: Id;
  displayName: string;
  phoneMasked: string | null;
  roles: Role[];
  status: UserStatus;
}

export interface AuditEntry {
  id: Id;
  occurredAt: string;
  actorId?: Id | null;
  actorRole?: Role;
  action: string;
  targetType: string;
  targetId?: Id | null;
  requestId: string;
  before?: Record<string, unknown> | null;
  after?: Record<string, unknown> | null;
}

export interface SystemSetting {
  key: string;
  value: unknown;
  critical: boolean;
  updatedAt: string;
  updatedBy?: Id | null;
}

export interface ChangeRequest {
  id: Id;
  settingKey: string;
  proposedValue: unknown;
  status: "PENDING" | "APPLIED" | "CANCELLED";
  requestedAt: string;
  applicableAt: string;
  appliedAt?: string | null;
}
