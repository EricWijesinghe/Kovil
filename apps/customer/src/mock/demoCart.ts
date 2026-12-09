import { lineKey, type CartLine } from "../cart/math";
import { MOCK_PRODUCTS } from "./catalog";

// Cart fixtures for the demo export. Kept out of demo.ts so the eager cart provider does not pull the
// whole demo module into the production bundle.

export const product = (id: string) => {
  const p = MOCK_PRODUCTS.find((x) => x.id === id);
  if (!p) throw new Error(`demo product missing: ${id}`);
  return p;
};

/** Cart line for a size of a product, in the first colour that has stock in that size. */
function line(productId: string, size: string, qty: number): CartLine {
  const p = product(productId);
  const v = p.variants.find((x) => x.size === size);
  if (!v) throw new Error(`demo variant missing: ${productId} ${size}`);
  return {
    key: lineKey(p.id, v.id),
    productId: p.id,
    variantId: v.id,
    title: p.title,
    variantLabel: `${v.size} / ${v.color}`,
    unitKrw: p.priceKrw,
    qty,
    stock: v.stock,
  };
}

export function demoCartLines(): CartLine[] {
  return [line("p-linen-shirt", "M", 1), line("p-knit-cardigan", "L", 1), line("p-wide-pants", "M", 2)];
}
