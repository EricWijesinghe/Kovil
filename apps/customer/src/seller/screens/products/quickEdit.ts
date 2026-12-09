import type { SellerProductStatus } from "../../../api/catalog";

/** Mirrors ProductDraftValidator on the server (MAX_STOCK); the server stays the authority. */
export const MAX_STOCK = 1_000_000;

/** Whole KRW price from the inline editor, or null when it is not a positive whole amount. */
export function parseKrwInput(input: string): number | null {
  const text = input.trim();
  if (!/^\d+$/.test(text)) return null;
  const n = Number(text);
  return Number.isSafeInteger(n) && n > 0 ? n : null;
}

/** Whole stock count 0..MAX_STOCK from the inline editor, or null. */
export function parseStockInput(input: string): number | null {
  const text = input.trim();
  if (!/^\d+$/.test(text)) return null;
  const n = Number(text);
  return Number.isSafeInteger(n) && n <= MAX_STOCK ? n : null;
}

/** Sale toggle the row offers: stop a live product, resume a paused one. */
export function saleToggle(status: SellerProductStatus): "stop" | "resume" | null {
  if (status === "LIVE") return "stop";
  if (status === "PAUSED") return "resume";
  return null;
}
