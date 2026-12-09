import type { Role } from "../auth/policy";
import type { Payout, PayoutStatus } from "../api/types";

/** UX hint only; the server enforces step-up above this amount (412 STEP_UP_REQUIRED). */
export const STEP_UP_THRESHOLD_KRW = 5_000_000;

export const PAYOUT_STATUSES: readonly PayoutStatus[] = ["PROPOSED", "APPROVED", "SENT", "FAILED", "REJECTED"];

/** Only ADMIN decides, and only proposals are decidable (server: ILLEGAL_TRANSITION otherwise). */
export const canDecidePayout = (payout: Pick<Payout, "status">, role: Role): boolean =>
  payout.status === "PROPOSED" && role === "ADMIN";

export const needsStepUp = (amountKrw: number): boolean => amountKrw > STEP_UP_THRESHOLD_KRW;

/** Parses a `YYYY-MM-DD` report date; blank means server default (today, Asia/Seoul). */
export const reportDateParam = (input: string): string | undefined => {
  const trimmed = input.trim();
  return /^\d{4}-\d{2}-\d{2}$/.test(trimmed) ? trimmed : undefined;
};

/** Sellers with released payable this week; the payout run pays only these. */
export const sellersToPay = (lines: readonly { payoutKrw: number }[]): number => lines.filter((l) => l.payoutKrw > 0).length;
