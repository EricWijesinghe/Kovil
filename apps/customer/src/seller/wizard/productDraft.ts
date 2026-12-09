import type { SellerProductDraft } from "./sellerApi";

/** Limits from openapi.yaml SellerProductDraft. */
export const LIMITS = {
  photos: 20, sizeLen: 16, colorLen: 32, variants: 200, stock: 1000000,
} as const;

export type ProductError = string; // i18n code under seller.reg.error.<code>

/** The option axes and the stock matrix, used by the registration options and photo steps. */
export interface VariantAxes {
  sizes: string[];
  colors: string[];
  /** Keyed by `${size}|${color}` (lowercased), so the matrix survives size and colour reordering. */
  stock: Record<string, number>;
}

export const stockKey = (size: string, color: string) => `${size}|${color}`.toLowerCase();
const uniqueCount = (xs: string[]) => new Set(xs.map((x) => x.toLowerCase())).size;

/** Size x colour matrix to contract variants. Missing stock cells default to 0. */
export function buildVariants(d: VariantAxes): SellerProductDraft["variants"] {
  // Stock keys may arrive in any case; normalise them the way stockKey writes them.
  const stock = Object.fromEntries(Object.entries(d.stock).map(([k, v]): [string, number] => [k.toLowerCase(), v]));
  return d.sizes.flatMap((size) =>
    d.colors.map((color) => ({ size, color, stock: stock[stockKey(size, color)] ?? 0 })),
  );
}

/** Photos are https URLs; at least one, at most the limit. */
export function photoErrors(d: { photos: string[] }): ProductError[] {
  if (d.photos.length === 0) return ["photosRequired"];
  if (d.photos.length > LIMITS.photos || d.photos.some((u) => !/^https:\/\/\S+$/.test(u))) return ["photoInvalid"];
  return [];
}

/** Option axes: at least one size and colour, unique labels within limits, sane stock. */
export function variantErrors(d: VariantAxes): ProductError[] {
  const errors: ProductError[] = [];
  if (d.sizes.length === 0 || d.colors.length === 0) return ["variantsRequired"];
  if (uniqueCount(d.sizes) !== d.sizes.length || uniqueCount(d.colors) !== d.colors.length) errors.push("duplicateAxis");
  if (d.sizes.some((s) => !s.trim() || s.length > LIMITS.sizeLen) || d.colors.some((c) => !c.trim() || c.length > LIMITS.colorLen)) {
    errors.push("axisLabelInvalid");
  }
  if (d.sizes.length * d.colors.length > LIMITS.variants) errors.push("variantsTooMany");
  const stocks = Object.values(d.stock);
  if (stocks.some((s) => !Number.isInteger(s) || s < 0 || s > LIMITS.stock)) errors.push("stockInvalid");
  return errors;
}
