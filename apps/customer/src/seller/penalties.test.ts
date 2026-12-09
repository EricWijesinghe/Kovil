import { describe, expect, it } from "vitest";
import { hasWarnings, isExposureLimited, warningReasonKey } from "./penalties";

const NOW = new Date("2027-03-09T00:00:00Z");

describe("isExposureLimited", () => {
  it("is limited until the block end, then not", () => {
    expect(isExposureLimited({ exposureBlockedUntil: "2027-03-10T00:00:00Z" }, NOW)).toBe(true);
    expect(isExposureLimited({ exposureBlockedUntil: "2027-03-08T00:00:00Z" }, NOW)).toBe(false);
  });

  it("is not limited without a block", () => {
    expect(isExposureLimited({ exposureBlockedUntil: null }, NOW)).toBe(false);
  });
});

describe("warnings", () => {
  it("shows the alert only with at least one warning", () => {
    expect(hasWarnings({ cumulative: 0 })).toBe(false);
    expect(hasWarnings({ cumulative: 2 })).toBe(true);
  });

  it("maps each warning kind to its reason key", () => {
    expect(warningReasonKey("SOLD_OUT_WARNING")).toBe("sellerNotices.warnings.kind.SOLD_OUT_WARNING");
    expect(warningReasonKey("RESPONSE_DELAY_WARNING")).toBe("sellerNotices.warnings.kind.RESPONSE_DELAY_WARNING");
  });
});
