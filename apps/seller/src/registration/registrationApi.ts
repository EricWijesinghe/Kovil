import { sellerRequest } from "../api";
import type { SellerProduct } from "../productApi";
import type { SellerSession } from "../session";
import type { AttributeValue } from "./exposureRules";
import type { RegAttributeSpec } from "./registrationRules";

/** Mirrors catalog Category; `name` is resolved for the request locale. */
export interface CategoryNode {
  readonly id: string;
  readonly slug: string;
  readonly name: string;
  readonly children: readonly CategoryNode[];
}

/** Mirrors AttributeSpec. Labels are bilingual; the caller picks the locale. */
export interface AttributeSpec extends RegAttributeSpec {
  readonly valueType: "TEXT" | "LONG_TEXT" | "DATE" | "BOOL" | "ENUM" | "TEXT_LIST" | "COUNTRY";
  readonly enumValues: readonly string[];
  readonly label: { readonly en: string; readonly ko: string };
  readonly legalBasis: string | null;
}

export interface AttributeSchema {
  readonly categorySlug: string;
  readonly attributes: readonly AttributeSpec[];
}

/** Mirrors SizeRow (cm); every measurement is optional. */
export interface SizeRow {
  readonly size: string;
  readonly chestCm?: number;
  readonly waistCm?: number;
  readonly lengthCm?: number;
}

/** Category tree in the given locale ("ko" or "en"); the list is public, the call still carries the seller token. */
export async function listCategoryTree(session: SellerSession, lang: string): Promise<readonly CategoryNode[]> {
  const page = await sellerRequest<{ readonly items: readonly CategoryNode[] }>(session, `/v1/categories?lang=${lang}`);
  return page.items;
}

export function getAttributeSchema(session: SellerSession, slug: string): Promise<AttributeSchema> {
  return sellerRequest<AttributeSchema>(session, `/v1/categories/${encodeURIComponent(slug)}/attribute-schema`);
}

export function createSellerProduct(session: SellerSession, body: unknown): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, "/v1/seller/products", { method: "POST", body });
}

/** SellerProductPatch: the variant list is replaced as a whole, which is what a draft edit wants. */
export function patchSellerProduct(session: SellerSession, id: string, body: unknown): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, `/v1/seller/products/${encodeURIComponent(id)}`, { method: "PATCH", body });
}

/** The body is the raw attribute map (no wrapper); the server validates it against the category schema. */
export function putSellerProductAttributes(session: SellerSession, id: string, attributes: Record<string, AttributeValue>): Promise<unknown> {
  return sellerRequest<unknown>(session, `/v1/seller/products/${encodeURIComponent(id)}/attributes`, { method: "PUT", body: attributes });
}

export function submitSellerProduct(session: SellerSession, id: string): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, `/v1/seller/products/${encodeURIComponent(id)}/submit`, { method: "POST" });
}
