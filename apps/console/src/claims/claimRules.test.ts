import { describe, expect, it } from "vitest";
import { canRequestForcedRefund, isPastDeadline, parseRefundAmount } from "./claimRules";

describe("parseRefundAmount", () => {
  it("accepts whole won with separators", () => {
    expect(parseRefundAmount("58,920")).toBe(58920);
    expect(parseRefundAmount(" 1000 ")).toBe(1000);
  });

  it("rejects zero, negatives, decimals and text", () => {
    expect(parseRefundAmount("0")).toBeNull();
    expect(parseRefundAmount("-5")).toBeNull();
    expect(parseRefundAmount("12.5")).toBeNull();
    expect(parseRefundAmount("abc")).toBeNull();
    expect(parseRefundAmount("")).toBeNull();
  });
});

describe("canRequestForcedRefund", () => {
  it("needs an amount and a non-blank reason", () => {
    expect(canRequestForcedRefund(58920, "defect confirmed")).toBe(true);
    expect(canRequestForcedRefund(null, "defect confirmed")).toBe(false);
    expect(canRequestForcedRefund(58920, "   ")).toBe(false);
  });
});

describe("isPastDeadline", () => {
  const NOW = Date.parse("2026-12-10T00:00:00Z");

  it("is true only after the due instant", () => {
    expect(isPastDeadline("2026-12-09T23:59:59Z", NOW)).toBe(true);
    expect(isPastDeadline("2026-12-10T01:00:00Z", NOW)).toBe(false);
  });

  it("treats a missing deadline as not passed", () => {
    expect(isPastDeadline(null, NOW)).toBe(false);
  });
});
