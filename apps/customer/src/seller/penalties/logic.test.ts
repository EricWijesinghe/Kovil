import { describe, expect, it } from "vitest";
import { isoDate, warningAlert } from "./logic";

const CLEAR = { warningsSinceBlock: 0, warningLimit: 3, exposureBlockedUntil: null };

describe("warning alert", () => {
  it("stays hidden while the seller has no warnings", () => {
    expect(warningAlert(CLEAR)).toBeNull();
  });

  it("shows the count of warnings before a block", () => {
    expect(warningAlert({ ...CLEAR, warningsSinceBlock: 2 })).toEqual({
      key: "sellerNotices.warningAlert",
      count: 2,
      limit: 3,
    });
  });

  it("shows the exposure block over the plain warning when a block runs", () => {
    expect(warningAlert({ warningsSinceBlock: 3, warningLimit: 3, exposureBlockedUntil: "2027-02-14T00:00:00Z" })).toEqual({
      key: "sellerNotices.blockAlert",
      count: 3,
      limit: 3,
    });
  });
});

describe("notice dates", () => {
  it("takes the calendar date from an ISO instant", () => {
    expect(isoDate("2027-02-05T00:00:00+09:00")).toBe("2027-02-05");
  });
});
