import { lineKey, type CartLine } from "../cart/math";
import type { CartItem, CartSeller } from "../api/commerceTypes";
import { MOCK_PRODUCTS, demoSellerOf } from "./catalog";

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

/** Seller groups for demo lines, shaped like the server cart (identity block per seller, E-Commerce Act art. 13). */
export function demoCartSellers(lines: readonly CartLine[]): CartSeller[] {
  const groups = new Map<string, CartSeller>();
  for (const l of lines) {
    const p = product(l.productId);
    const identity = demoSellerOf(p.id);
    const v = p.variants.find((x) => x.id === l.variantId);
    if (!v) throw new Error(`demo variant missing: ${l.productId} ${l.variantId}`);
    const item: CartItem = {
      skuId: v.id,
      productId: p.id,
      productTitle: p.title,
      size: v.size,
      color: v.color,
      qty: l.qty,
      unitPriceKrw: l.unitKrw,
      lineTotalKrw: l.unitKrw * l.qty,
      available: true,
      availableStock: v.stock,
    };
    const group = groups.get(identity.name) ?? {
      sellerId: identity.name,
      identity,
      subtotalKrw: 0,
      shippingKrw: 0,
      freeShippingMinKrw: null,
      items: [],
    };
    groups.set(identity.name, { ...group, subtotalKrw: group.subtotalKrw + item.lineTotalKrw, items: [...group.items, item] });
  }
  return [...groups.values()];
}
