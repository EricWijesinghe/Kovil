import { sellerRequest } from "../api";
import type { SellerSession } from "../session";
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

/** Category tree in the given locale ("ko" or "en"); the list is public, the call still carries the seller token. */
export async function listCategoryTree(session: SellerSession, lang: string): Promise<readonly CategoryNode[]> {
  const page = await sellerRequest<{ readonly items: readonly CategoryNode[] }>(session, `/v1/categories?lang=${lang}`);
  return page.items;
}

export function getAttributeSchema(session: SellerSession, slug: string): Promise<AttributeSchema> {
  return sellerRequest<AttributeSchema>(session, `/v1/categories/${encodeURIComponent(slug)}/attribute-schema`);
}
