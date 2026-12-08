import { describe, expect, it } from "vitest";
import { MAX_ADJUST_POINTS, parseAdjust, parseMemberId, signedPoints } from "./pointsRules";

describe("parseMemberId", () => {
  it("accepts positive integer ids and trims whitespace", () => {
    expect(parseMemberId(" 88213 ")).toBe(88213);
  });
  it("rejects zero, signs, decimals and free text", () => {
    expect(parseMemberId("0")).toBeNull();
    expect(parseMemberId("-4")).toBeNull();
    expect(parseMemberId("1.5")).toBeNull();
    expect(parseMemberId("M-88213")).toBeNull();
  });
});

describe("parseAdjust", () => {
  it("accepts whole points in range with a reason", () => {
    expect(parseAdjust("1000", " improper earning ")).toEqual({ ok: true, points: 1000, reason: "improper earning" });
  });
  it("rejects zero, fractions and anything above the cap", () => {
    expect(parseAdjust("0", "x")).toEqual({ ok: false, error: "amount" });
    expect(parseAdjust("1.5", "x")).toEqual({ ok: false, error: "amount" });
    expect(parseAdjust(String(MAX_ADJUST_POINTS + 1), "x")).toEqual({ ok: false, error: "amount" });
  });
  it("requires a non-blank reason", () => {
    expect(parseAdjust("100", "   ")).toEqual({ ok: false, error: "reason" });
  });
});

describe("signedPoints", () => {
  it("prefixes earns with plus and spends with minus", () => {
    expect(signedPoints(1000)).toBe("+1,000");
    expect(signedPoints(-500)).toBe("−500");
  });
});
