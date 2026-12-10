import type { SettlementLine } from "../../api/sellerMoney";

/** Basis points to a percent label: 400 to "4%", 150 to "1.5%". Never trailing zeros. */
export function rateLabel(bp: number): string {
  return `${Number((bp / 100).toFixed(2))}%`;
}

/** What is still owed to the seller on one line after clawbacks. */
export function remainingPayable(line: SettlementLine): number {
  return line.payableKrw - line.refundedPayableKrw;
}

export interface NextSettlement {
  /** Scheduled release day, YYYY-MM-DD. */
  date: string;
  amountKrw: number;
  count: number;
}

/** The earliest scheduled release among pending lines, with the amount and order count due that day. */
export function nextSettlementOf(lines: SettlementLine[]): NextSettlement | null {
  const pending = lines.filter((l) => l.status === "PENDING" && l.releaseAt !== null);
  if (pending.length === 0) return null;
  const dayOf = (l: SettlementLine) => (l.releaseAt ?? "").slice(0, 10);
  const date = pending.map(dayOf).sort()[0] as string;
  const due = pending.filter((l) => dayOf(l) === date);
  return { date, amountKrw: due.reduce((sum, l) => sum + remainingPayable(l), 0), count: due.length };
}
