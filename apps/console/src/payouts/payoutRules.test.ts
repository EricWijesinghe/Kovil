import { describe, expect, it } from "vitest";
import { canDecidePayout, needsStepUp, reportDateParam, sellersToPay, STEP_UP_THRESHOLD_KRW } from "./payoutRules";

describe("canDecidePayout", () => {
  it("lets ADMIN decide a PROPOSED payout only", () => {
    expect(canDecidePayout({ status: "PROPOSED" }, "ADMIN")).toBe(true);
    expect(canDecidePayout({ status: "APPROVED" }, "ADMIN")).toBe(false);
  });

  it("denies STAFF even on PROPOSED payouts", () => {
    expect(canDecidePayout({ status: "PROPOSED" }, "STAFF")).toBe(false);
  });
});

describe("needsStepUp", () => {
  it("flags amounts strictly above the threshold", () => {
    expect(needsStepUp(STEP_UP_THRESHOLD_KRW)).toBe(false);
    expect(needsStepUp(STEP_UP_THRESHOLD_KRW + 1)).toBe(true);
  });
});

describe("reportDateParam", () => {
  it("passes a trimmed ISO date and drops blanks or malformed input", () => {
    expect(reportDateParam(" 2026-12-07 ")).toBe("2026-12-07");
    expect(reportDateParam("")).toBeUndefined();
    expect(reportDateParam("12/07/2026")).toBeUndefined();
  });
});

describe("sellersToPay", () => {
  it("counts only sellers with a positive released payout", () => {
    expect(sellersToPay([{ payoutKrw: 1000 }, { payoutKrw: 0 }, { payoutKrw: 250 }])).toBe(2);
    expect(sellersToPay([])).toBe(0);
  });
});
