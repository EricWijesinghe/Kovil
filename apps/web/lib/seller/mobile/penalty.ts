import type { SellerPenaltyStatus } from "./api";

export type PenaltyAlert = { key: "seller.notices.blockAlert" | "seller.notices.warningAlert"; count: number; limit: number };

/** Home alert (S-31): an active exposure block outranks the warning count. Null when clear. */
export function penaltyAlert(status: Pick<SellerPenaltyStatus, "warningsSinceBlock" | "warningLimit" | "exposureBlockedUntil">): PenaltyAlert | null {
  if (status.exposureBlockedUntil) {
    return { key: "seller.notices.blockAlert", count: status.warningsSinceBlock, limit: status.warningLimit };
  }
  if (status.warningsSinceBlock > 0) {
    return { key: "seller.notices.warningAlert", count: status.warningsSinceBlock, limit: status.warningLimit };
  }
  return null;
}
