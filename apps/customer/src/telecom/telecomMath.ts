import type { TelecomArcStatus, TelecomListing } from "../api/telecom";

export const VISA_CHOICES = ["D-2", "D-4", "D-8", "E-7", "F-2", "F-4", "F-5"] as const;
export const ARC_CHOICES: TelecomArcStatus[] = ["HOLDER", "APPLYING", "NONE"];
export const MAX_STAY_DAYS = 3650;

const MINUTES_PER_HOUR = 60;
const MINUTES_PER_DAY = 1440;

/** Parses the stay-length field. Returns null for anything outside 0..MAX_STAY_DAYS. */
export function parseStayDays(raw: string): number | null {
  if (!/^\d{1,4}$/.test(raw.trim())) return null;
  const days = Number(raw.trim());
  return days <= MAX_STAY_DAYS ? days : null;
}

/** Eligible first, then unknown, then ineligible; cheapest first inside each group. */
export function sortForCompare(listings: TelecomListing[]): TelecomListing[] {
  const rank = (l: TelecomListing) => (l.eligible === true ? 0 : l.eligible === null ? 1 : 2);
  return [...listings].sort((a, b) => rank(a) - rank(b) || a.priceKrw - b.priceKrw);
}

export type ActivationBucket = "INSTANT" | "UNDER_HOUR" | "UNDER_DAY" | "DAYS";

/** Coarse activation time for the compare card. Partners quote minutes; the card shows a bucket. */
export function activationBucket(minutes: number): ActivationBucket {
  if (minutes <= 0) return "INSTANT";
  if (minutes < MINUTES_PER_HOUR) return "UNDER_HOUR";
  if (minutes < MINUTES_PER_DAY) return "UNDER_DAY";
  return "DAYS";
}

/** Data allowance in GB, or null for unlimited plans (dataMb is null). */
export function dataGb(dataMb: number | null): number | null {
  return dataMb === null ? null : Math.round((dataMb / 1024) * 10) / 10;
}

export const reasonKey = (reason: string) => `telecom.reason.${reason}`;
