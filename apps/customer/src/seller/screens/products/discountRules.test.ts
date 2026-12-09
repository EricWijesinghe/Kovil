import { describe, expect, it } from "vitest";
import { discountedPriceKrw, formatWhen, parseDateTime, parsePercent, parsePrePrice, parseWindow } from "./discountRules";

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

describe("parseDateTime", () => {
  it("reads the prototype's local 'YYYY-MM-DD HH:mm' form as the seller's local time", () => {
    expect(parseDateTime("2026-12-08 00:00")).toBe(new Date(2026, 11, 8, 0, 0).getTime());
    expect(parseDateTime(" 2026-12-14T23:59 ")).toBe(new Date(2026, 11, 14, 23, 59).getTime());
  });

  it("still reads ISO strings", () => {
    expect(parseDateTime("2026-12-08T00:00:00Z")).toBe(Date.parse("2026-12-08T00:00:00Z"));
  });

  it.each(["2026-02-30 10:00", "2026-12-08 24:00", "2026-12-08 10:60", "soon"])("rejects %j", (text) => {
    expect(parseDateTime(text)).toBeNaN();
  });
});

describe("parseWindow with local time", () => {
  it("accepts the prototype window and returns ISO times", () => {
    const range = parseWindow("2026-12-08 00:00", "2026-12-14 23:59", NOW);
    expect(range).toEqual({
      startsAt: new Date(2026, 11, 8, 0, 0).toISOString(),
      endsAt: new Date(2026, 11, 14, 23, 59).toISOString(),
    });
  });
});

describe("formatWhen", () => {
  it("round-trips through parseDateTime", () => {
    const iso = new Date(2026, 11, 8, 9, 5).toISOString();
    expect(formatWhen(iso)).toBe("2026-12-08 09:05");
    expect(parseDateTime(formatWhen(iso))).toBe(Date.parse(iso));
  });
});
