import { describe, expect, it } from "vitest";
import { penaltyAlert } from "./penalty";

const CLEAR = { warningsSinceBlock: 0, warningLimit: 3, exposureBlockedUntil: null };

describe("penalty alert", () => {
  it("is hidden for a clear seller", () => {
    expect(penaltyAlert(CLEAR)).toBeNull();
  });

  it("warns with the count before a block", () => {
    expect(penaltyAlert({ ...CLEAR, warningsSinceBlock: 1 })).toEqual({ key: "seller.notices.warningAlert", count: 1, limit: 3 });
  });

  it("reports the block while exposure is restricted", () => {
    expect(penaltyAlert({ warningsSinceBlock: 3, warningLimit: 3, exposureBlockedUntil: "2027-02-14T00:00:00Z" })).toEqual({
      key: "seller.notices.blockAlert",
      count: 3,
      limit: 3,
    });
  });
});
