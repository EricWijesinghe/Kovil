import type { components } from "@kovil/api/schema";

/** Contract Role enum (openapi.yaml components.schemas.Role). Mobile only ever receives CUSTOMER or SELLER. */
export type Role = "DEVELOPER" | "ADMIN" | "STAFF" | "SELLER" | "CUSTOMER";
/** Catalog shapes come from the generated contract (packages/api schema.ts), not hand-written copies. */
type Schemas = components["schemas"];
export type Fit = Schemas["Fit"];
export type Variant = Schemas["Variant"];
/** Measurements in cm, one row per size (clothing first, ADR-030 scope). */
export type SizeRow = Schemas["SizeRow"];
/** Seller identity block shown above the fold (FR-CUS-008, E-Commerce Act art. 20). */
export type SellerIdentity = Schemas["SellerIdentity"];
/** Translation fields of ProductDetail (docs/openapi-pending/c1-browse-pdp-04-product-translation.yaml); fold into the generated schema. */
export interface ProductTranslationFields {
  description?: string;
  originalTitle?: string;
  originalDescription?: string;
  originalImages?: string[];
  originalAvailable?: boolean;
}
export type Product = Schemas["ProductDetail"] & ProductTranslationFields;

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
