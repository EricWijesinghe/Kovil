import { describe, expect, it } from "vitest";
import { canDecidePayout, canProposePayoutBatch, needsStepUp, reportDateParam, STEP_UP_THRESHOLD_KRW } from "./payoutRules";

describe("canDecidePayout", () => {
  it("lets ADMIN decide a PROPOSED payout only", () => {
    expect(canDecidePayout({ status: "PROPOSED" }, "ADMIN")).toBe(true);
    expect(canDecidePayout({ status: "APPROVED" }, "ADMIN")).toBe(false);
  });

  it("denies STAFF even on PROPOSED payouts", () => {
    expect(canDecidePayout({ status: "PROPOSED" }, "STAFF")).toBe(false);
  });

  it("lets FINANCE approve or reject PROPOSED payouts (maker-checker is enforced by the server)", () => {
    expect(canDecidePayout({ status: "PROPOSED" }, "FINANCE")).toBe(true);
    expect(canDecidePayout({ status: "APPROVED" }, "FINANCE")).toBe(false);
  });
});

describe("canProposePayoutBatch", () => {
  it("lets FINANCE and ADMIN propose a batch, STAFF cannot", () => {
    expect(canProposePayoutBatch("FINANCE")).toBe(true);
    expect(canProposePayoutBatch("ADMIN")).toBe(true);
    expect(canProposePayoutBatch("STAFF")).toBe(false);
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
