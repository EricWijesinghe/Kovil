// Pure fee-rate rules for the admin fee screens. Rates travel as basis points (100 bp = 1 %).
import { canEditCommission, canEditPaymentFee, type Role } from "../auth/policy";

export const NOTICE_DAYS = 30;
const DAY_MS = 86_400_000;
const KST_OFFSET = "+09:00";
const KST_MS_OFFSET = 9 * 3_600_000;

export type FeeHistoryRow = {
  categoryId: number | null;
  rateBp: number;
  effectiveFrom: string;
  pending: boolean;
};

/** Current rate of a group: the newest effective version, else the default rate. */
export const currentBpOf = (rows: readonly FeeHistoryRow[], fallbackBp: number): number =>
  rows.find((r) => !r.pending)?.rateBp ?? fallbackBp;

/** A percent typed by an admin ("2.5") to bp; null when not a number or outside 0..maxBp. */
export const percentToBp = (input: string, maxBp: number): number | null => {
  const percent = Number(input.trim());
  if (input.trim() === "" || !Number.isFinite(percent)) return null;
  const bp = Math.round(percent * 100);
  return bp >= 0 && bp <= maxBp ? bp : null;
};

export const bpToPercent = (bp: number): string => String(bp / 100);

/** Keys of the lines that report a ready change, in table order. */
export const readyLineKeys = (ready: Readonly<Record<string, boolean>>, order: readonly string[]): string[] =>
  order.filter((key) => ready[key] === true);

/** PG contract rate cell: the rate when set, "-" when not set (never an invented value). */
export const pgRateText = (bp: number | null): string => (bp === null ? "-" : `${bpToPercent(bp)} %`);

export const isIncrease = (currentBp: number, nextBp: number): boolean => nextBp > currentBp;

/** Earliest date an increase may take effect: KST calendar day of `now` plus the notice window. */
export const earliestIncreaseDate = (now: Date): string =>
  new Date(now.getTime() + KST_MS_OFFSET + NOTICE_DAYS * DAY_MS).toISOString().slice(0, 10);

/** Date-only input value to the instant sent to the API (midnight KST). */
export const effectiveFromParam = (date: string): string => `${date}T00:00:00${KST_OFFSET}`;

/** Increases need a date at or after the notice window; cuts apply immediately. */
export const dateIsValid = (currentBp: number, nextBp: number, date: string, now: Date): boolean => {
  if (!isIncrease(currentBp, nextBp)) return true;
  return date !== "" && date >= earliestIncreaseDate(now);
};

export type FeeTab = "commission" | "payment" | "history";

/** Tabs a role sees: commission for ADMIN+, payment fee (결제수수료) and history for FINANCE+ (SP 2.8). */
export const feeTabsFor = (role: Role): FeeTab[] => {
  if (!canEditPaymentFee(role)) return [];
  return canEditCommission(role) ? ["commission", "payment", "history"] : ["payment", "history"];
};
