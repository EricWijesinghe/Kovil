import { describe, expect, it } from "vitest";
import { isoDate, normalizePayoutDraft, validatePayoutDraft } from "./logic";

describe("payout draft validation", () => {
  it("accepts a 3-digit bank code and a 6-20 digit account", () => {
    expect(validatePayoutDraft({ bankCode: "004", accountNo: "12345678" })).toEqual([]);
  });

  it("strips spaces and hyphens typed into the account number", () => {
    expect(validatePayoutDraft({ bankCode: "088", accountNo: "123-456 789" })).toEqual([]);
    expect(normalizePayoutDraft({ bankCode: "0 88", accountNo: "1-2 3" }).accountNo).toBe("123");
  });

  it("rejects a bank code that is not exactly 3 digits", () => {
    expect(validatePayoutDraft({ bankCode: "04", accountNo: "12345678" })).toEqual(["bankCodeInvalid"]);
    expect(validatePayoutDraft({ bankCode: "0401", accountNo: "12345678" })).toEqual(["bankCodeInvalid"]);
  });

  it("rejects an account shorter than 6 or longer than 20 digits, or with letters", () => {
    expect(validatePayoutDraft({ bankCode: "004", accountNo: "12345" })).toEqual(["accountInvalid"]);
    expect(validatePayoutDraft({ bankCode: "004", accountNo: "1".repeat(21) })).toEqual(["accountInvalid"]);
    expect(validatePayoutDraft({ bankCode: "004", accountNo: "12ab5678" })).toEqual(["accountInvalid"]);
  });

  it("reports every failing field at once", () => {
    expect(validatePayoutDraft({ bankCode: "", accountNo: "" })).toEqual(["bankCodeInvalid", "accountInvalid"]);
  });
});

describe("isoDate", () => {
  it("returns the calendar date part and empty for missing values", () => {
    expect(isoDate("2026-12-07T09:30:00Z")).toBe("2026-12-07");
    expect(isoDate(null)).toBe("");
    expect(isoDate(undefined)).toBe("");
  });
});
