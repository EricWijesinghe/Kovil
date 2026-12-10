import type { PaymentRefunds } from "../api/types";

export const DASH = "—";
/** Invoice monitor amber threshold: hours since entry that the seller had to ship within. */
export const INVOICE_OVERDUE_HOURS = 48;
/** Outline small button, styled like primitives Button ghost so a Link can carry it. */
export const SM_OUTLINE = "inline-flex h-8 items-center justify-center rounded-[10px] border border-[#cccccc] bg-white px-3 text-xs font-bold text-ink hover:bg-black/[0.03]";

export const isOverDeadline = (hours: number): boolean => hours > INVOICE_OVERDUE_HOURS;

/** Basis points to a percent string: 340 -> "3.4%". Null (no settlement line yet) -> DASH. */
export const formatRateBp = (bp: number | null): string => (bp === null ? DASH : `${bp / 100}%`);

/** Latest cancel instant and the last refund approval number the PG has reported. */
export const cancelInfo = (payments: readonly PaymentRefunds[]): { canceledAt: string | null; approvalNo: string | null } => {
  const canceled = payments.map((p) => p.canceledAt).filter((at): at is string => at !== null).sort();
  const approvals = payments.flatMap((p) => p.refunds).map((r) => r.approvalNo).filter((no): no is string => no !== null);
  return { canceledAt: canceled.at(-1) ?? null, approvalNo: approvals.at(-1) ?? null };
};

/** Status moments newest first; index 0 is the current step. Does not mutate input. */
export const timelineNewestFirst = <T extends { at: string }>(history: readonly T[]): T[] =>
  [...history].sort((a, b) => Date.parse(b.at) - Date.parse(a.at));

/** Card for the drawer: "Visa •• 1234". No last four means no card line (DASH). Brand is optional. */
export const cardLabel = (brand: string | null, last4: string | null): string =>
  last4 === null ? DASH : `${brand ?? DASH} •• ${last4}`;

/** Payment whose cancel certificate the drawer resends: the latest one with a refund, or null. */
export const certifiablePaymentId = (payments: readonly PaymentRefunds[]): string | null =>
  payments.filter((p) => p.refunds.length > 0).at(-1)?.paymentId ?? null;
