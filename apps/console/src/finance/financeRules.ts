import type { PaymentRefunds, SellerWeeklyStatement } from "../api/types";

/** Overseas card help request opens after this many business days (A-18, server rule). */
export const HELP_AFTER_BUSINESS_DAYS = 10;

const DAY_MS = 86_400_000;
const KST_OFFSET_MS = 9 * 3_600_000;

/**
 * Weekdays after the KST day of `since` up to the KST day of `now`. Mirrors the server rule: Monday
 * to Friday, no holiday calendar. UX hint only; the server decides.
 */
export function businessDaysSince(since: string, now: number): number {
  const start = Math.floor((Date.parse(since) + KST_OFFSET_MS) / DAY_MS);
  const end = Math.floor((now + KST_OFFSET_MS) / DAY_MS);
  let count = 0;
  for (let day = start + 1; day <= end; day++) {
    const weekday = (((day + 4) % 7) + 7) % 7; // 1970-01-01 was a Thursday; 0 = Sunday
    if (weekday !== 0 && weekday !== 6) count++;
  }
  return count;
}

/** Cancel time of a payment: the payment's cancel time, else its first refund (server rule). */
export function cancelAnchor(payment: PaymentRefunds): string | null {
  return payment.canceledAt ?? payment.refunds[0]?.createdAt ?? null;
}

/** Help is offered for overseas card payments once 10 business days have passed since the cancel. */
export function canRequestHelp(payment: PaymentRefunds, now: number): boolean {
  const anchor = cancelAnchor(payment);
  return payment.overseasCard && anchor !== null && businessDaysSince(anchor, now) >= HELP_AFTER_BUSINESS_DAYS;
}

/** Statement formula of A-19: payment - sales commission - payment commission + coupon/point cover. */
export function statementFormulaHolds(s: SellerWeeklyStatement): boolean {
  return s.payableKrw === s.paymentKrw - s.salesCommissionKrw - s.paymentCommissionKrw + s.couponPointKrw;
}

/** A statement pays out once, and only when something is payable. */
export function canPayStatement(s: SellerWeeklyStatement): boolean {
  return s.payoutId === null && s.payableKrw > 0;
}
