import { describe, expect, it } from "vitest";
import { canAgree, NO_CLAUSES, toAgreement } from "./logic";

const STATUS = { termsVersion: "2026-12-09", feeNoticeVersion: "2026-12-09", agreed: false, agreedAt: null };

describe("seller terms clauses", () => {
  it("blocks agreement until all three required clauses are ticked", () => {
    expect(canAgree(NO_CLAUSES)).toBe(false);
    expect(canAgree({ ...NO_CLAUSES, terms: true, fee: true })).toBe(false);
    expect(canAgree({ ...NO_CLAUSES, terms: true, fee: true, privacy: true })).toBe(true);
  });

  it("does not require the optional marketing clause", () => {
    expect(canAgree({ terms: true, fee: true, privacy: true, promo: false })).toBe(true);
  });

  it("echoes the server versions and the ticked clauses", () => {
    const body = toAgreement(STATUS, { terms: true, fee: true, privacy: true, promo: true });
    expect(body).toEqual({
      termsVersion: "2026-12-09",
      feeNoticeVersion: "2026-12-09",
      termsAccepted: true,
      feeNoticeAccepted: true,
      privacyEntrustmentAccepted: true,
      marketingOptIn: true,
    });
  });
});
