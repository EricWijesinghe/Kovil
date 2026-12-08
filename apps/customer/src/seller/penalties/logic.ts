import type { PenaltyStatus } from "./penaltyApi";

export type PenaltyBanner =
  | { kind: "none" }
  | { kind: "restricted"; until: string }
  | { kind: "warning"; count: number; threshold: number };

/** Restriction wins over plain warnings; no banner when the seller has no warnings. */
export function bannerFor(status: PenaltyStatus): PenaltyBanner {
  if (status.restricted && status.restrictedUntil) {
    return { kind: "restricted", until: status.restrictedUntil };
  }
  if (status.warnings.length > 0) {
    return { kind: "warning", count: status.warnings.length, threshold: status.threshold };
  }
  return { kind: "none" };
}
