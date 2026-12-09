import type { Product, Variant } from "../api/types";

/** Distinct sizes in chart order, so the picker reads S, M, L regardless of variant order. */
export function sizesOf(product: Product): string[] {
  const seen = new Set(product.variants.map((v) => v.size));
  const ordered = product.sizeChart.map((r) => r.size).filter((s) => seen.has(s));
  const extra = [...seen].filter((s) => !ordered.includes(s));
  return [...ordered, ...extra];
}

export function colorsOf(product: Product, size: string): string[] {
  return [...new Set(product.variants.filter((v) => v.size === size).map((v) => v.color))];
}

export function findVariant(product: Product, size: string, color: string): Variant | undefined {
  return product.variants.find((v) => v.size === size && v.color === color);
}

/** Size is unavailable when every colour for it is sold out. */
export function isSizeSoldOut(product: Product, size: string): boolean {
  return product.variants.filter((v) => v.size === size).every((v) => v.stock <= 0);
}

/** First in-stock variant for a size, else undefined (drives the default colour pick). */
export function firstInStock(product: Product, size: string): Variant | undefined {
  return product.variants.find((v) => v.size === size && v.stock > 0);
}

/** Buyer-facing size: the converted US size is the label, the Korean size sits small beside it (c-option). */
export function sizeLabelOf(product: Product, size: string): { label: string; kr: string | null } {
  const us = product.variants.find((v) => v.size === size && v.usSize)?.usSize ?? null;
  return us ? { label: us, kr: size } : { label: size, kr: null };
}
