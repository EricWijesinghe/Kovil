import type { PaymentRefunds, PgCancelCheck, WeeklyStatement } from "../api/types";

/** Business days after the last refund before the PG is asked (mirrors PaymentRefundAdminService). */
export const PG_CHECK_BUSINESS_DAYS = 10;

/** The PG check applies to overseas card payments that have a refund. */
export const canRunPgCheck = (payment: PaymentRefunds): boolean => payment.overseasCard && payment.refunds.length > 0;

/** Message key for a PG check result: the status when eligible, the remaining wait otherwise. */
export const pgCheckMessage = (check: PgCancelCheck): { key: string; args: Record<string, string | number> } =>
  check.eligible && check.pgStatus !== null
    ? { key: "fin.refunds.pgCheck.result", args: { status: check.pgStatus } }
    : { key: "fin.refunds.pgCheck.tooEarly", args: { days: check.businessDaysElapsed, required: PG_CHECK_BUSINESS_DAYS } };

/** A week with no ledger movement at all shows the empty state instead of zero rows. */
export const statementIsEmpty = (s: WeeklyStatement): boolean =>
  [s.paymentKrw, s.refundKrw, s.commissionKrw, s.couponPointKrw, s.sellerPayableKrw, s.payoutKrw, s.netPayableKrw].every(
    (v) => v === 0,
  );

/** Only a saved week can propose its payout, and only once. */
export const canProposeWeeklyPayout = (s: WeeklyStatement): boolean => s.persisted && s.payoutBatchId === null;

const pad2 = (n: number): string => String(n).padStart(2, "0");

/** YYYY-MM-DD from local calendar fields (no UTC shift). */
export const toIsoDay = (d: Date): string => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;

/** Monday of the week that holds `today`, then the Mondays going back `count - 1` weeks. */
export const recentWeekStarts = (today: Date, count: number): string[] => {
  const mondayOffset = (today.getDay() + 6) % 7;
  return Array.from({ length: count }, (_, i) =>
    toIsoDay(new Date(today.getFullYear(), today.getMonth(), today.getDate() - mondayOffset - 7 * i)),
  );
};
