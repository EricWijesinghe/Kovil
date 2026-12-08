/** Contract Role enum (openapi.yaml components.schemas.Role). Mobile only ever receives CUSTOMER or SELLER. */
export type Role = "DEVELOPER" | "ADMIN" | "STAFF" | "SELLER" | "CUSTOMER";
export type Fit = "slim" | "regular" | "relaxed" | "oversized";

export interface Variant {
  id: string;
  size: string;
  color: string;
  stock: number;
}

/** Measurements in cm, one row per size (clothing first, ADR-030 scope). */
export interface SizeRow {
  size: string;
  chestCm?: number;
  waistCm?: number;
  lengthCm?: number;
}

/** Seller identity block shown above the fold (FR-CUS-008, E-Commerce Act art. 20). */
export interface SellerIdentity {
  name: string;
  representative: string;
  mailOrderNo: string;
  businessNo: string;
  contact: string;
}

export interface Product {
  id: string;
  title: string;
  brand: string;
  category: string;
  priceKrw: number;
  compareAtKrw?: number;
  fit: Fit;
  originCountry?: string;
  images: string[];
  variants: Variant[];
  sizeChart: SizeRow[];
  seller: SellerIdentity;
  isNew?: boolean | undefined;
  isBest?: boolean | undefined;
}

export interface Me {
  id: string;
  name: string;
  locale: string;
  roles: Role[];
}

/** refreshToken is set for mobile (SecureStore); null on web, where the refresh cookie is used. */
export interface Session {
  accessToken: string;
  refreshToken: string | null;
  me: Me;
}

export interface Page<T> {
  items: T[];
  nextCursor: string | null;
}

/** Search and list row (openapi ProductSummary). */
export interface ProductSummary {
  id: string;
  title: string;
  brand: string;
  priceKrw: number;
  compareAtKrw?: number | undefined;
  thumbnailUrl: string;
  isNew?: boolean | undefined;
  isBest?: boolean | undefined;
}

/** Category tree node; `name` is resolved for the request locale. */
export interface Category {
  id: string;
  slug: string;
  name: string;
  icon: string | null;
  children: Category[];
}

export interface NewProductDraft {
  title: string;
  brand: string;
  categoryId: string;
  priceKrw: number;
  fit: Fit;
  variants: Omit<Variant, "id">[];
}
