import type { PenaltyStatus } from "./penaltiesApi";

export interface WarningAlert {
  /** i18n key for the alert copy. */
  key: "sellerNotices.blockAlert" | "sellerNotices.warningAlert";
  count: number;
  limit: number;
}

/** Home alert (S-31): the exposure block outranks the warning count. Null when the seller is clear. */
export function warningAlert(status: Pick<PenaltyStatus, "warningsSinceBlock" | "warningLimit" | "exposureBlockedUntil">): WarningAlert | null {
  if (status.exposureBlockedUntil) {
    return { key: "sellerNotices.blockAlert", count: status.warningsSinceBlock, limit: status.warningLimit };
  }
  if (status.warningsSinceBlock > 0) {
    return { key: "sellerNotices.warningAlert", count: status.warningsSinceBlock, limit: status.warningLimit };
  }
  return null;
}

/** Calendar date (YYYY-MM-DD) of an ISO instant, for notice effective dates. */
export const isoDate = (iso: string): string => iso.slice(0, 10);
