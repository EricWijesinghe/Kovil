/** KRW is an integer amount (ADR-029, no floats). Manual grouping avoids Intl gaps on Hermes. */
export function formatKrw(amount: number): string {
  if (!Number.isInteger(amount)) throw new RangeError(`KRW amount must be an integer, got ${amount}`);
  const sign = amount < 0 ? "-" : "";
  const digits = String(Math.abs(amount)).replace(/\B(?=(\d{3})+(?!\d))/g, ",");
  return `${sign}₩${digits}`;
}

/** Whole-percent saving versus the compare-at price; 0 when there is no real saving. */
export function savePct(p: { priceKrw: number; compareAtKrw?: number | undefined }): number {
  if (!p.compareAtKrw || p.compareAtKrw <= p.priceKrw) return 0;
  return Math.round((1 - p.priceKrw / p.compareAtKrw) * 100);
}
