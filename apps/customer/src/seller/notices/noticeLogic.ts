import type { FeeNotice } from "../../api/sellerMoney";

export type FeeChange = "INCREASE" | "DECREASE" | "UNCHANGED";

/** Direction of a published rate change. Increases need the 30-day notice; cuts apply at once. */
export function feeChange(n: Pick<FeeNotice, "previousRateBp" | "rateBp">): FeeChange {
  if (n.previousRateBp === null || n.rateBp === n.previousRateBp) return "UNCHANGED";
  return n.rateBp > n.previousRateBp ? "INCREASE" : "DECREASE";
}

/** Warning meter fill, 0 to 100 percent of the threshold. */
export function warningPercent(count: number, threshold: number): number {
  if (threshold <= 0) return 100;
  return Math.min(100, Math.max(0, Math.round((count / threshold) * 100)));
}
