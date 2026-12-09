/** Parses a KRW amount typed by staff. Only whole won above zero is accepted. */
export const parseRefundAmount = (raw: string): number | null => {
  const digits = raw.replace(/[,\s]/g, "");
  if (!/^\d+$/.test(digits)) return null;
  const value = Number(digits);
  return Number.isSafeInteger(value) && value > 0 ? value : null;
};

/** A discretionary refund needs an amount and a non-blank reason before it can be requested. */
export const canRequestForcedRefund = (amount: number | null, reason: string): boolean =>
  amount !== null && reason.trim().length > 0;

/** True once the business-day help deadline has passed (missing deadline counts as not passed). */
export const isPastDeadline = (dueAt: string | null | undefined, nowMs: number): boolean =>
  typeof dueAt === "string" && Date.parse(dueAt) < nowMs;
