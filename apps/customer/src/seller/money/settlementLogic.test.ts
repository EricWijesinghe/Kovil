import { describe, expect, it } from "vitest";
import type { SettlementLine } from "../../api/sellerMoney";
import { nextReleaseAt, rateLabel, remainingPayable } from "./settlementLogic";

const line: SettlementLine = {
  sellerOrderId: "s1",
  orderId: "o1",
  createdAt: "2026-12-01T00:00:00Z",
  confirmedAt: null,
  releaseAt: null,
  status: "RELEASED",
  grossKrw: 10_000,
  commissionKrw: 400,
  pgFeeKrw: 150,
  payableKrw: 9_450,
  refundedPayableKrw: 1_000,
  commissionRateBp: 400,
  pgFeeRateBp: 150,
  sellerCouponDiscountKrw: 0,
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

describe("nextReleaseAt", () => {
  it("returns the earliest release among pending lines only", () => {
    const pending = (releaseAt: string | null): SettlementLine => ({ ...line, status: "PENDING", releaseAt });
    const lines: SettlementLine[] = [
      pending("2026-12-16T00:00:00Z"),
      pending("2026-12-14T00:00:00Z"),
      { ...line, status: "RELEASED", releaseAt: "2026-12-01T00:00:00Z" },
      pending(null),
    ];
    expect(nextReleaseAt(lines)).toBe("2026-12-14T00:00:00Z");
  });

  it("returns null when nothing is scheduled", () => {
    expect(nextReleaseAt([{ ...line, status: "RELEASED", releaseAt: null }])).toBeNull();
  });
});
