import { describe, expect, it } from "vitest";
import { canSubmitTakedown, isOnDay, localDay, TAKEDOWN_MEMO_MAX } from "./productDeleteRules";

describe("canSubmitTakedown", () => {
  it("requires a reason", () => {
    expect(canSubmitTakedown("", "")).toBe(false);
    expect(canSubmitTakedown("PRICING_ERROR", "")).toBe(true);
  });

  it("requires a memo for OTHER, and rejects blank or whitespace memos", () => {
    expect(canSubmitTakedown("OTHER", "")).toBe(false);
    expect(canSubmitTakedown("OTHER", "   ")).toBe(false);
    expect(canSubmitTakedown("OTHER", "counterfeit tag")).toBe(true);
  });

  it("caps the memo at the server limit", () => {
    expect(canSubmitTakedown("FALSE_CLAIM", "x".repeat(TAKEDOWN_MEMO_MAX))).toBe(true);
    expect(canSubmitTakedown("FALSE_CLAIM", "x".repeat(TAKEDOWN_MEMO_MAX + 1))).toBe(false);
  });
});

describe("isOnDay", () => {
  it("matches a product registered on the selected local day only", () => {
    const morning = new Date(2027, 0, 5, 9, 30).toISOString();
    const nextDay = new Date(2027, 0, 6, 0, 5).toISOString();
    expect(isOnDay(morning, "2027-01-05")).toBe(true);
    expect(isOnDay(morning, "2027-01-06")).toBe(false);
    expect(isOnDay(nextDay, "2027-01-06")).toBe(true);
  });

  it("formats the local calendar day as YYYY-MM-DD", () => {
    expect(localDay(new Date(2027, 10, 3, 23, 59))).toBe("2027-11-03");
  });
});
