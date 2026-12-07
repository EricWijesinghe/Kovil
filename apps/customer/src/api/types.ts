export type Role = "CUSTOMER" | "SELLER";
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
}

export interface Me {
  id: string;
  name: string;
  roles: Role[];
}

export interface Session {
  accessToken: string;
  me: Me;
}

export interface NewProductDraft {
  title: string;
  brand: string;
  category: string;
  priceKrw: number;
  fit: Fit;
  variants: Omit<Variant, "id">[];
}
