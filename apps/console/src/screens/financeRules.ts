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
