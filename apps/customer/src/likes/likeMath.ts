/** Optimistic counter update for the heart. Never drops below zero. */
export function toggledCount(count: number, liked: boolean): number {
  return Math.max(count + (liked ? 1 : -1), 0);
}

/** A wishlisted product is on sale when it is live and its compare-at price is above the price. */
export function isOnSale(p: { status: string; priceKrw: number; compareAtKrw: number | null }): boolean {
  return p.status === "LIVE" && p.compareAtKrw !== null && p.compareAtKrw > p.priceKrw;
}
