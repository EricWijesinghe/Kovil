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

const CM_PER_INCH = 2.54;

/** Garment measurement as "52 cm / 20.5 in". The inch part is a For-reference conversion (C-25). */
export function formatCmInch(cm: number): string {
  if (!Number.isFinite(cm) || cm < 0) throw new RangeError(`Measurement must be a non-negative number, got ${cm}`);
  const inch = Math.round((cm / CM_PER_INCH) * 10) / 10;
  return `${cm} cm / ${inch} in`;
}
