import { describe, expect, it } from "vitest";
import type { PaymentRefunds, SellerWeeklyStatement } from "../api/types";
import { businessDaysSince, canPayStatement, canRequestHelp, cancelAnchor, statementFormulaHolds } from "./financeRules";

// 2026-11-23 is a Monday; 2026-12-07 is the Monday ten business days later.
const MON_NOV_23 = "2026-11-23T01:00:00Z";
const MON_DEC_7_NOON_KST = Date.parse("2026-12-07T12:00:00+09:00");

const payment = (overrides: Partial<PaymentRefunds> = {}): PaymentRefunds => ({
  paymentId: "p1",
  orderId: "o1",
  status: "CANCELED",
  overseasCard: true,
  amountKrw: 50_000,
  refundedKrw: 50_000,
  canceledAt: MON_NOV_23,
  refunds: [],
  ...overrides,
});

const statement = (overrides: Partial<SellerWeeklyStatement> = {}): SellerWeeklyStatement => ({
  id: "s1",
  sellerId: "seller",
  weekStart: "2026-12-07",
  weekEnd: "2026-12-14",
  paymentKrw: 10_000,
  salesCommissionKrw: 1_000,
  paymentCommissionKrw: 300,
  couponPointKrw: 500,
  payableKrw: 9_200,
  payoutId: null,
  ...overrides,
});

describe("businessDaysSince", () => {
  it("skips weekends and counts up to the KST day", () => {
    expect(businessDaysSince(MON_NOV_23, MON_DEC_7_NOON_KST)).toBe(10);
  });

  it("is zero within the same KST day", () => {
    expect(businessDaysSince("2026-12-09T00:30:00+09:00", Date.parse("2026-12-09T23:00:00+09:00"))).toBe(0);
  });
});

describe("canRequestHelp", () => {
  it("opens only for overseas card payments after 10 business days", () => {
    expect(canRequestHelp(payment(), MON_DEC_7_NOON_KST)).toBe(true);
    expect(canRequestHelp(payment(), Date.parse("2026-12-04T12:00:00+09:00"))).toBe(false);
    expect(canRequestHelp(payment({ overseasCard: false }), MON_DEC_7_NOON_KST)).toBe(false);
  });

  it("uses the first refund time when the payment has no cancel time", () => {
    const partial = payment({ canceledAt: null, refunds: [{ refundId: "r", amountKrw: 1, createdAt: MON_NOV_23, approvalNo: null }] });
    expect(cancelAnchor(partial)).toBe(MON_NOV_23);
    expect(canRequestHelp(partial, MON_DEC_7_NOON_KST)).toBe(true);
  });

  it("is closed when there is no cancel time or refund", () => {
    expect(canRequestHelp(payment({ canceledAt: null }), MON_DEC_7_NOON_KST)).toBe(false);
  });
});

describe("statement rules", () => {
  it("holds the A-19 formula", () => {
    expect(statementFormulaHolds(statement())).toBe(true);
    expect(statementFormulaHolds(statement({ payableKrw: 9_000 }))).toBe(false);
  });

  it("pays only unpaid, positive statements", () => {
    expect(canPayStatement(statement())).toBe(true);
    expect(canPayStatement(statement({ payoutId: "x" }))).toBe(false);
    expect(canPayStatement(statement({ payableKrw: 0 }))).toBe(false);
  });
});
