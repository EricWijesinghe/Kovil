import type { BuyNowItem } from "../api/commerce";

export const BUY_NOW_MAX_QTY = 99;

/**
 * Buy-now items from the PDP link (?buyNowSku=&buyNowQty=). Null when absent or malformed, so checkout
 * falls back to the server cart. The server re-validates the SKU and prices it; no price is sent.
 */
export function parseBuyNow(sku: string | undefined, qty: string | undefined): BuyNowItem[] | null {
  if (!sku) return null;
  const n = Number(qty ?? "1");
  if (!Number.isInteger(n) || n < 1 || n > BUY_NOW_MAX_QTY) return null;
  return [{ skuId: sku, qty: n }];
}
