import type { components } from "@kovil/api/schema";

/** Contract Role enum (openapi.yaml components.schemas.Role). Mobile only ever receives CUSTOMER or SELLER. */
export type Role = "DEVELOPER" | "ADMIN" | "STAFF" | "SELLER" | "CUSTOMER";
/** Catalog shapes come from the generated contract (packages/api schema.ts), not hand-written copies. */
type Schemas = components["schemas"];
export type Fit = Schemas["Fit"];
export type Variant = Schemas["Variant"];
/** Measurements in cm, one row per size (clothing first, ADR-030 scope). */
export type SizeRow = Schemas["SizeRow"];
/** US/EU/UK/JP reference size for a chart row (For reference only). */
export type SizeReference = Schemas["SizeReference"];
/** Seller identity block shown above the fold (FR-CUS-008, E-Commerce Act art. 20). */
export type SellerIdentity = Schemas["SellerIdentity"];
/** Product detail, including the translation fields (description, originalTitle, originalImages, originalAvailable). */
export type Product = Schemas["ProductDetail"];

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

export type Page<T> = Schemas["CursorPageInfo"] & { items: T[] };

/** Search and list row (openapi ProductSummary). */
// shortcut: compareAtKrw widened to accept explicit undefined (exactOptionalPropertyTypes), matching prior callers.
export type ProductSummary = Omit<Schemas["ProductSummary"], "compareAtKrw"> & { compareAtKrw?: number | undefined };

/** Category tree node; `name` is resolved for the request locale. */
export type Category = Schemas["Category"];

export interface NewProductDraft {
  title: string;
  brand: string;
  categoryId: string;
  priceKrw: number;
  fit: Fit;
  variants: Omit<Variant, "id">[];
}
