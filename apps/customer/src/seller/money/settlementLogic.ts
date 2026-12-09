import type { SettlementLine } from "../../api/sellerMoney";

/** Earliest scheduled release among pending lines (ISO string), or null when nothing is scheduled. */
export function nextReleaseAt(lines: SettlementLine[]): string | null {
  let next: string | null = null;
  for (const l of lines) {
    if (l.status !== "PENDING" || l.releaseAt === null) continue;
    if (next === null || Date.parse(l.releaseAt) < Date.parse(next)) next = l.releaseAt;
  }
  return next;
}

/** Basis points to a percent label: 400 to "4%", 150 to "1.5%". Never trailing zeros. */
export function rateLabel(bp: number): string {
  return `${Number((bp / 100).toFixed(2))}%`;
}

/** What is still owed to the seller on one line after clawbacks. */
export function remainingPayable(line: SettlementLine): number {
  return line.payableKrw - line.refundedPayableKrw;
}
