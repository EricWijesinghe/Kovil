import type { SettlementLine } from "../../api/sellerMoney";

/** Basis points to a percent label: 400 to "4%", 150 to "1.5%". Never trailing zeros. */
export function rateLabel(bp: number): string {
  return `${Number((bp / 100).toFixed(2))}%`;
}

/** What is still owed to the seller on one line after clawbacks. */
export function remainingPayable(line: SettlementLine): number {
  return line.payableKrw - line.refundedPayableKrw;
}
