import { describe, expect, it } from "vitest";
import { parseManual, parsePolicy, wholeNumber, type ManualForm, type PolicyForm } from "./pointsRules";

const POLICY: PolicyForm = {
  reviewTextPoints: "100", reviewPhotoPoints: "500", ootdPoints: "1000",
  commentPoints: "10", commentDailyMax: "10", validityMonths: "12",
};
const MANUAL: ManualForm = { userId: "42", points: "1000", reason: "  Goodwill  " };

describe("wholeNumber", () => {
  it("accepts digits only", () => {
    expect(wholeNumber(" 1200 ")).toBe(1200);
    expect(wholeNumber("-1")).toBeNull();
    expect(wholeNumber("1.5")).toBeNull();
    expect(wholeNumber("1,000")).toBeNull();
    expect(wholeNumber("")).toBeNull();
  });
});

describe("parsePolicy", () => {
  it("returns the policy for valid amounts", () => {
    expect(parsePolicy(POLICY)).toEqual({
      ok: true,
      value: { reviewTextPoints: 100, reviewPhotoPoints: 500, ootdPoints: 1000, commentPoints: 10, commentDailyMax: 10, validityMonths: 12 },
    });
  });

  it("rejects a zero or over-long validity period", () => {
    expect(parsePolicy({ ...POLICY, validityMonths: "0" })).toEqual({ ok: false, errors: ["pts.err.validity"] });
    expect(parsePolicy({ ...POLICY, validityMonths: "61" })).toEqual({ ok: false, errors: ["pts.err.validity"] });
  });

  it("reports every bad field at once", () => {
    const result = parsePolicy({ ...POLICY, reviewTextPoints: "x", commentDailyMax: "1001" });
    expect(result).toEqual({ ok: false, errors: ["pts.err.amount", "pts.err.dailyLimit"] });
  });

  it("allows zero earn amounts and a zero daily comment cap", () => {
    expect(parsePolicy({ ...POLICY, commentPoints: "0", commentDailyMax: "0" }).ok).toBe(true);
  });
});

describe("parseManual", () => {
  it("trims the reason and returns numeric fields", () => {
    expect(parseManual(MANUAL)).toEqual({ ok: true, value: { userId: 42, points: 1000, reason: "Goodwill" } });
  });

  it("requires a reason, a positive amount and a member id", () => {
    expect(parseManual({ ...MANUAL, reason: "   " })).toEqual({ ok: false, errors: ["pts.err.reason"] });
    expect(parseManual({ ...MANUAL, points: "0" })).toEqual({ ok: false, errors: ["pts.err.points"] });
    expect(parseManual({ ...MANUAL, userId: "" })).toEqual({ ok: false, errors: ["pts.err.member"] });
  });

  it("caps the reason at 500 characters", () => {
    expect(parseManual({ ...MANUAL, reason: "x".repeat(501) })).toEqual({ ok: false, errors: ["pts.err.reason"] });
  });
});
