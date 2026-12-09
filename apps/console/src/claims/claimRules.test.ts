import { describe, expect, it } from "vitest";
import { DISCRETIONARY_REASON_MAX, isDiscretionaryValid, parseRefundAmount, validateDiscretionary } from "./claimRules";

describe("parseRefundAmount", () => {
  it("accepts a whole positive amount", () => {
    expect(parseRefundAmount(" 58920 ")).toBe(58920);
  });

  it("rejects zero, decimals, signs, separators and blanks", () => {
    for (const raw of ["0", "1.5", "-10", "1,000", "", "   ", "₩100"]) {
      expect(parseRefundAmount(raw)).toBeNull();
    }
  });

  it("rejects numbers longer than twelve digits", () => {
    expect(parseRefundAmount("1234567890123")).toBeNull();
  });
});

describe("validateDiscretionary", () => {
  it("passes a valid amount and reason", () => {
    const errors = validateDiscretionary("58920", "Not as described");
    expect(errors).toEqual({ amount: false, reason: false });
    expect(isDiscretionaryValid(errors)).toBe(true);
  });

  it("flags a blank reason and a reason over the limit", () => {
    expect(validateDiscretionary("100", "   ").reason).toBe(true);
    expect(validateDiscretionary("100", "x".repeat(DISCRETIONARY_REASON_MAX + 1)).reason).toBe(true);
    expect(validateDiscretionary("100", "x".repeat(DISCRETIONARY_REASON_MAX)).reason).toBe(false);
  });

  it("flags an invalid amount and blocks submit", () => {
    const errors = validateDiscretionary("0", "reason");
    expect(errors.amount).toBe(true);
    expect(isDiscretionaryValid(errors)).toBe(false);
  });
});
