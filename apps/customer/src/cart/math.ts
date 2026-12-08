export interface CartLine {
  key: string; // productId + variant id, one line per variant
  productId: string;
  variantId: string;
  title: string;
  variantLabel: string;
  unitKrw: number;
  qty: number;
  stock: number;
  /** Server seller group; undefined for the guest/local cart (one implicit group). */
  sellerId?: string;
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

export const isSoldOut = (line: CartLine): boolean => line.stock <= 0;

/** Sold-out lines are unchecked: they stay visible but never count toward a group subtotal or free-shipping progress. */
export function purchasableSubtotal(lines: readonly CartLine[]): number {
  return cartTotal(lines.filter((l) => !isSoldOut(l)));
}

export interface SellerGroup {
  sellerId: string | undefined;
  lines: CartLine[];
  subtotal: number;
  shipping: number;
  /** KRW still needed for free shipping in this group, 0 when reached. */
  remainingForFree: number;
  /** 0..100 for the free-shipping progress bar. */
  progressPct: number;
}

/** Groups lines by seller in first-seen order; each group gets its own shipping and free-shipping progress. */
export function groupBySeller(lines: readonly CartLine[]): SellerGroup[] {
  const order: (string | undefined)[] = [];
  const byId = new Map<string | undefined, CartLine[]>();
  for (const line of lines) {
    const bucket = byId.get(line.sellerId);
    if (bucket) bucket.push(line);
    else {
      order.push(line.sellerId);
      byId.set(line.sellerId, [line]);
    }
  }
  return order.map((sellerId) => {
    const groupLines = byId.get(sellerId) ?? [];
    const subtotal = purchasableSubtotal(groupLines);
    return {
      sellerId,
      lines: groupLines,
      subtotal,
      shipping: shippingFee(subtotal),
      remainingForFree: Math.max(0, FREE_SHIP_KRW - subtotal),
      progressPct: Math.min(100, Math.round((subtotal / FREE_SHIP_KRW) * 100)),
    };
  });
}
