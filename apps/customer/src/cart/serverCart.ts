import type { Cart } from "../api/commerceTypes";
import { lineKey, type CartLine } from "./math";

/** Maps the server cart (sku-level, grouped by seller) to the flat local line model. variantId carries the skuId. */
export function toCartLines(cart: Cart): CartLine[] {
  return cart.sellers.flatMap((s) =>
    s.items.map((i) => ({
      key: lineKey(i.productId, i.skuId),
      productId: i.productId,
      variantId: i.skuId,
      title: i.productTitle,
      variantLabel: `${i.size} / ${i.color}`,
      unitKrw: i.unitPriceKrw,
      qty: i.qty,
      stock: i.availableStock,
      soldOut: !i.available,
    })),
  );
}

/** Guest lines in the shape the server merge endpoint expects. variantId carries the skuId. */
export function toMergeItems(lines: readonly CartLine[]): { skuId: string; qty: number }[] {
  return lines.map((l) => ({ skuId: l.variantId, qty: l.qty }));
}
