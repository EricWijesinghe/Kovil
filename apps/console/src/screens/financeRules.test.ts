import { describe, expect, it } from "vitest";
import type { PaymentRefunds, PgCancelCheck, WeeklyStatement } from "../api/types";
import { canProposeWeeklyPayout, canRunPgCheck, pgCheckMessage, recentWeekStarts, statementIsEmpty } from "./financeRules";

const refund: PaymentRefunds = {
  paymentId: "pay-1",
  orderId: "ord-1",
  status: "CANCELED",
  overseasCard: true,
  amountKrw: 50_000,
  refundedKrw: 20_000,
  canceledAt: null,
  refunds: [{ refundId: "r1", amountKrw: 20_000, createdAt: "2026-12-01T00:00:00Z", approvalNo: null }],
};

const statement = (over: Partial<WeeklyStatement> = {}): WeeklyStatement => ({
  weekStart: "2026-12-07",
  weekEnd: "2026-12-14",
  paymentKrw: 0,
  refundKrw: 0,
  commissionKrw: 0,
  salesCommissionKrw: 0,
  paymentCommissionKrw: 0,
  couponPointKrw: 0,
  statementKrw: 0,
  sellerPayableKrw: 0,
  payoutKrw: 0,
  netPayableKrw: 0,
  payoutBatchId: null,
  persisted: false,
  ...over,
});

describe("refund PG check", () => {
  it("applies to overseas card payments with a refund only", () => {
    expect(canRunPgCheck(refund)).toBe(true);
    expect(canRunPgCheck({ ...refund, overseasCard: false })).toBe(false);
    expect(canRunPgCheck({ ...refund, refunds: [] })).toBe(false);
  });

  it("shows the PG status when eligible and the remaining wait otherwise", () => {
    const eligible: PgCancelCheck = { paymentId: "pay-1", businessDaysElapsed: 12, eligible: true, pgStatus: "PARTIAL_CANCELED", refundedKrw: 20_000 };
    expect(pgCheckMessage(eligible)).toEqual({ key: "fin.refunds.pgCheck.result", args: { status: "PARTIAL_CANCELED" } });

    const early: PgCancelCheck = { ...eligible, businessDaysElapsed: 4, eligible: false, pgStatus: null };
    expect(pgCheckMessage(early)).toEqual({ key: "fin.refunds.pgCheck.tooEarly", args: { days: 4, required: 10 } });
  });
});

describe("weekly statement", () => {
  it("is empty only when every figure is zero", () => {
    expect(statementIsEmpty(statement())).toBe(true);
    expect(statementIsEmpty(statement({ couponPointKrw: 500 }))).toBe(false);
  });

  it("proposes a payout only once for a saved week", () => {
    expect(canProposeWeeklyPayout(statement({ persisted: true }))).toBe(true);
    expect(canProposeWeeklyPayout(statement({ persisted: false }))).toBe(false);
    expect(canProposeWeeklyPayout(statement({ persisted: true, payoutBatchId: "b1" }))).toBe(false);
  });
});

describe("recentWeekStarts", () => {
  it("lists the Monday of this week and the Mondays before it", () => {
    // 2026-12-10 is a Thursday; its Monday is 2026-12-07.
    expect(recentWeekStarts(new Date(2026, 11, 10), 3)).toEqual(["2026-12-07", "2026-11-30", "2026-11-23"]);
  });

  it("maps a Sunday to the Monday six days earlier", () => {
    expect(recentWeekStarts(new Date(2026, 11, 13), 1)).toEqual(["2026-12-07"]);
  });
});
