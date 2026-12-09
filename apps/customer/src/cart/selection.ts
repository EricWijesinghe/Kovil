import { lineKey, type CartLine } from "./math";

export interface CartGroup {
  id: string;
  name?: string | undefined;
  subtotalKrw: number;
  lines: CartLine[];
}

/** Shape of a server cart seller group, reduced to what grouping reads. */
export interface SellerGroupInput {
  sellerId: string;
  identity: { name: string };
  subtotalKrw: number;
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

/** Groups lines by seller. Without server sellers (demo or guest), one flat group holds every line. */
export function groupCart(lines: readonly CartLine[], sellers: readonly SellerGroupInput[]): CartGroup[] {
  if (sellers.length === 0) {
    return [{ id: "all", subtotalKrw: lines.reduce((sum, l) => sum + l.unitKrw * l.qty, 0), lines: [...lines] }];
  }
  return sellers.map((s) => {
    const keys = new Set(s.items.map((i) => lineKey(i.productId, i.skuId)));
    return { id: s.sellerId, name: s.identity.name, subtotalKrw: s.subtotalKrw, lines: lines.filter((l) => keys.has(l.key)) };
  });
}
