import type { NewProductDraft } from "../api/types";

export type DraftError =
  | "titleRequired" | "titleTooLong" | "brandRequired" | "categoryRequired"
  | "priceInvalid" | "variantsRequired" | "variantDuplicate" | "stockInvalid";

export const MAX_VARIANTS = 50; // FR-SEL-004 (Assumption: 50 per product)
export const MAX_TITLE = 120;

/** Returns i18n-ready error codes (seller.error.<code>); empty array means valid. */
export function validateDraft(d: NewProductDraft): DraftError[] {
  const errors: DraftError[] = [];
  const title = d.title.trim();
  if (!title) errors.push("titleRequired");
  else if (title.length > MAX_TITLE) errors.push("titleTooLong");
  if (!d.brand.trim()) errors.push("brandRequired");
  if (!d.category.trim()) errors.push("categoryRequired");
  if (!Number.isInteger(d.priceKrw) || d.priceKrw < 100) errors.push("priceInvalid");
  if (d.variants.length === 0 || d.variants.length > MAX_VARIANTS) errors.push("variantsRequired");
  const keys = d.variants.map((v) => `${v.size}|${v.color}`.toLowerCase());
  if (new Set(keys).size !== keys.length) errors.push("variantDuplicate");
  if (d.variants.some((v) => !Number.isInteger(v.stock) || v.stock < 0)) errors.push("stockInvalid");
  return errors;
}

export function emptyDraft(): NewProductDraft {
  return { title: "", brand: "", category: "tops", priceKrw: 0, fit: "regular", variants: [] };
}
