import { describe, expect, it } from "vitest";
import type { SettlementLine } from "../../api/sellerMoney";
import { nextSettlementOf, rateLabel, remainingPayable } from "./settlementLogic";

const line: SettlementLine = {
  sellerOrderId: "s1",
  orderId: "o1",
  createdAt: "2026-12-01T00:00:00Z",
  status: "RELEASED",
  grossKrw: 10_000,
  commissionKrw: 400,
  pgFeeKrw: 150,
  payableKrw: 9_450,
  refundedPayableKrw: 1_000,
  commissionRateBp: 400,
  pgFeeRateBp: 150,
  sellerCouponDiscountKrw: 0,
  releaseAt: null,
  releasedAt: "2026-12-07T00:00:00Z",
  paymentMethod: "DOMESTIC_CARD",
};

describe("rateLabel", () => {
  it("drops trailing zeros and keeps half points", () => {
    expect(rateLabel(400)).toBe("4%");
    expect(rateLabel(150)).toBe("1.5%");
    expect(rateLabel(1000)).toBe("10%");
    expect(rateLabel(0)).toBe("0%");
  });
});

describe("remainingPayable", () => {
  it("subtracts the seller share already clawed back", () => {
    expect(remainingPayable(line)).toBe(8_450);
  });
});

describe("nextSettlementOf", () => {
  const makeLine = (over: Partial<SettlementLine>): SettlementLine => ({
    sellerOrderId: "s", orderId: "o", createdAt: "2026-12-01T00:00:00Z", status: "PENDING",
    grossKrw: 10_000, commissionKrw: 300, pgFeeKrw: 100, payableKrw: 9_600, refundedPayableKrw: 0,
    commissionRateBp: 300, pgFeeRateBp: 100, sellerCouponDiscountKrw: 0,
    releaseAt: null, releasedAt: null, paymentMethod: null, ...over,
  });

  it("is null when nothing is pending", () => {
    expect(nextSettlementOf([makeLine({ status: "RELEASED" })])).toBeNull();
  });

  it("sums lines due on the earliest release day only", () => {
    const next = nextSettlementOf([
      makeLine({ releaseAt: "2026-12-14T00:00:00Z" }),
      makeLine({ releaseAt: "2026-12-14T09:00:00Z", refundedPayableKrw: 1_600 }),
      makeLine({ releaseAt: "2026-12-21T00:00:00Z" }),
    ]);
    expect(next).toEqual({ date: "2026-12-14", amountKrw: 9_600 + 8_000, count: 2 });
  });
});
