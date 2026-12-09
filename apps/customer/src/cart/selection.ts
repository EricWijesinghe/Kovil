import { lineKey, type CartLine } from "./math";

export interface CartGroup {
  id: string;
  name?: string | undefined;
  subtotalKrw: number;
  /** Server quote for this seller's shipping; absent for a flat guest group. */
  shippingKrw?: number | undefined;
  freeShippingMinKrw?: number | null | undefined;
  lines: CartLine[];
}

/** Shape of a server cart seller group, reduced to what grouping reads. */
export interface SellerGroupInput {
  sellerId: string;
  identity: { name: string };
  subtotalKrw: number;
  shippingKrw: number;
  freeShippingMinKrw?: number | null;
  items: { productId: string; skuId: string }[];
}

/** Lines the buyer can still act on: not sold out. */
export function liveLines(lines: readonly CartLine[]): CartLine[] {
  return lines.filter((l) => !l.soldOut);
}

/** Drops keys that are gone or sold out, so a selection never keeps an unbuyable line. */
export function pruneSelection(selected: readonly string[], lines: readonly CartLine[]): string[] {
  const live = new Set(liveLines(lines).map((l) => l.key));
  return selected.filter((key) => live.has(key));
}

/** Select all when not everything live is selected; otherwise clear the selection. */
export function toggleSelectAll(selected: readonly string[], lines: readonly CartLine[]): string[] {
  const live = liveLines(lines).map((l) => l.key);
  return live.length > 0 && live.every((key) => selected.includes(key)) ? [] : live;
}

/** Share of the free-shipping threshold reached, 0..100, for the seller progress bar. */
export function freeShipProgress(subtotalKrw: number, thresholdKrw: number): number {
  if (thresholdKrw <= 0) return 100;
  return Math.min(100, Math.floor((subtotalKrw / thresholdKrw) * 100));
}

export type ShippingDisplay =
  | { kind: "free" }
  | { kind: "fee"; feeKrw: number; moreForFreeKrw?: number | undefined; progress?: number | undefined };

/**
 * What a seller group shows for shipping, from the server quote: free, or the fee with the gap to the
 * free threshold and its progress bar (only when the seller offers free shipping at all).
 */
export function shippingDisplay(
  subtotalKrw: number,
  shippingKrw: number,
  freeShippingMinKrw: number | null | undefined,
): ShippingDisplay {
  if (shippingKrw === 0) return { kind: "free" };
  if (!freeShippingMinKrw) return { kind: "fee", feeKrw: shippingKrw };
  return {
    kind: "fee",
    feeKrw: shippingKrw,
    moreForFreeKrw: Math.max(0, freeShippingMinKrw - subtotalKrw),
    progress: freeShipProgress(subtotalKrw, freeShippingMinKrw),
  };
}

/** Groups lines by seller. Without server sellers (demo or guest), one flat group holds every line. */
export function groupCart(lines: readonly CartLine[], sellers: readonly SellerGroupInput[]): CartGroup[] {
  if (sellers.length === 0) {
    return [{ id: "all", subtotalKrw: lines.reduce((sum, l) => sum + l.unitKrw * l.qty, 0), lines: [...lines] }];
  }
  return sellers.map((s) => {
    const keys = new Set(s.items.map((i) => lineKey(i.productId, i.skuId)));
    return {
      id: s.sellerId,
      name: s.identity.name,
      subtotalKrw: s.subtotalKrw,
      shippingKrw: s.shippingKrw,
      freeShippingMinKrw: s.freeShippingMinKrw,
      lines: lines.filter((l) => keys.has(l.key)),
    };
  });
}
