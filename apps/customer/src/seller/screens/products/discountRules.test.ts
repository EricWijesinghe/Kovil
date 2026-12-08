import { describe, expect, it } from "vitest";
import { discountedPriceKrw, parsePercent, parsePrePrice, parseWindow } from "./discountRules";

const NOW = new Date("2026-12-08T00:00:00Z");

describe("discountedPriceKrw", () => {
  it("takes the percent off the pre-discount price, rounding the discount down", () => {
    expect(discountedPriceKrw(64_400, 18)).toBe(52_808);
    expect(discountedPriceKrw(1_001, 33)).toBe(671);
  });
});

describe("parsePrePrice", () => {
  it("accepts a whole KRW amount and returns null for a missing or non-integer price", () => {
    expect(parsePrePrice("64400")).toBe(64_400);
    expect(parsePrePrice(undefined)).toBeNull();
    expect(parsePrePrice("12.5")).toBeNull();
    expect(parsePrePrice("abc")).toBeNull();
  });
});

describe("parsePercent", () => {
  it("accepts whole numbers from 1 to 90 only", () => {
    expect(parsePercent(" 18 ")).toBe(18);
    expect(parsePercent("0")).toBeNull();
    expect(parsePercent("91")).toBeNull();
    expect(parsePercent("12.5")).toBeNull();
    expect(parsePercent("abc")).toBeNull();
  });
});

describe("parseWindow", () => {
  it("returns ISO bounds for a forward window in the future", () => {
    expect(parseWindow("2026-12-09T00:00:00Z", "2026-12-14T23:59:00Z", NOW)).toEqual({
      startsAt: "2026-12-09T00:00:00.000Z",
      endsAt: "2026-12-14T23:59:00.000Z",
    });
  });

  it("rejects an end before the start, an end in the past, or unparsable input", () => {
    expect(parseWindow("2026-12-10T00:00:00Z", "2026-12-09T00:00:00Z", NOW)).toBeNull();
    expect(parseWindow("2026-12-01T00:00:00Z", "2026-12-02T00:00:00Z", NOW)).toBeNull();
    expect(parseWindow("nope", "2026-12-14T00:00:00Z", NOW)).toBeNull();
  });
});
