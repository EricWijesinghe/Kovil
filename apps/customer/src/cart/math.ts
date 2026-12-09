export interface CartLine {
  key: string; // productId + variant id, one line per variant
  productId: string;
  variantId: string;
  title: string;
  variantLabel: string;
  unitKrw: number;
  qty: number;
  stock: number;
  /** Server says the SKU cannot be bought now; the cart shows it greyed and blocks checkout. */
  soldOut?: boolean;
}

export const MAX_QTY = 10;

/** Stable line key so the same variant merges into one line. */
export function lineKey(productId: string, variantId: string): string {
  return `${productId}:${variantId}`;
}

/** Adds qty to a line, clamped to stock and MAX_QTY. Returns a new array (immutable). */
export function addLine(lines: readonly CartLine[], next: Omit<CartLine, "key" | "qty"> & { qty?: number }): CartLine[] {
  const key = lineKey(next.productId, next.variantId);
  const existing = lines.find((l) => l.key === key);
  const want = (existing?.qty ?? 0) + (next.qty ?? 1);
  const qty = clampQty(want, next.stock);
  if (qty <= 0) return [...lines];
  if (existing) return lines.map((l) => (l.key === key ? { ...l, qty, stock: next.stock, unitKrw: next.unitKrw } : l));
  return [...lines, { ...next, key, qty }];
}

/** Cart option change (C-29): the line's quantity moves to the new variant, clamped to its stock; the old line is dropped. */
export function swapVariant(lines: readonly CartLine[], key: string, next: Omit<CartLine, "key" | "qty">): CartLine[] {
  const old = lines.find((l) => l.key === key);
  if (!old) return [...lines];
  return addLine(
    lines.filter((l) => l.key !== key),
    { ...next, qty: old.qty },
  );
}

export function setQty(lines: readonly CartLine[], key: string, qty: number): CartLine[] {
  if (qty <= 0) return lines.filter((l) => l.key !== key);
  return lines.map((l) => (l.key === key ? { ...l, qty: clampQty(qty, l.stock) } : l));
}

export function clampQty(qty: number, stock: number): number {
  return Math.max(0, Math.min(Math.floor(qty), stock, MAX_QTY));
}

export function cartTotal(lines: readonly CartLine[]): number {
  return lines.reduce((sum, l) => sum + l.unitKrw * l.qty, 0);
}

export function cartCount(lines: readonly CartLine[]): number {
  return lines.reduce((sum, l) => sum + l.qty, 0);
}

/** Fee-free shipping threshold (FR-CUS-008 display). Values are a shortcut until shipping rules are on the server. */
export const FREE_SHIP_KRW = 50_000;
export function shippingFee(subtotal: number): number {
  return subtotal === 0 || subtotal >= FREE_SHIP_KRW ? 0 : 3_000;
}
