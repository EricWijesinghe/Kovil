import { describe, expect, it } from "vitest";
import type { SellerVariant } from "./productApi";
import { changedStock, discountProblem, discountedPriceKrw, localDateTime, parseWholeNumber, tabCount, takedownReasonKey, PRODUCT_TABS } from "./productRules";

const variant = (id: string, stock: number): SellerVariant => ({ id, size: "55", color: "블랙", stock });
const NOW = new Date("2026-12-08T00:00:00Z");
const DAY = 24 * 60 * 60 * 1000;

describe("parseWholeNumber", () => {
  it("accepts whole numbers and rejects blanks, decimals and negatives", () => {
    expect(parseWholeNumber(" 64400 ")).toBe(64400);
    expect(parseWholeNumber("")).toBeNull();
    expect(parseWholeNumber("1.5")).toBeNull();
    expect(parseWholeNumber("-3")).toBeNull();
  });
});

describe("discountedPriceKrw", () => {
  it("rounds the discount down, as the backend does", () => {
    expect(discountedPriceKrw(64400, 18)).toBe(52808);
    expect(discountedPriceKrw(999, 50)).toBe(500);
  });
});

describe("discountProblem", () => {
  const startsAt = new Date(NOW.getTime() + DAY);
  const endsAt = new Date(NOW.getTime() + 7 * DAY);

  it("passes a valid window", () => {
    expect(discountProblem({ percent: 18, startsAt, endsAt, now: NOW })).toBeNull();
  });

  it("rejects percents outside 1..90", () => {
    expect(discountProblem({ percent: 0, startsAt, endsAt, now: NOW })).toBe("percent");
    expect(discountProblem({ percent: 91, startsAt, endsAt, now: NOW })).toBe("percent");
    expect(discountProblem({ percent: 1.5, startsAt, endsAt, now: NOW })).toBe("percent");
  });

  it("rejects an end that is not after the start", () => {
    expect(discountProblem({ percent: 10, startsAt, endsAt: startsAt, now: NOW })).toBe("period");
  });

  it("rejects an end that is already in the past", () => {
    const pastEnd = new Date(NOW.getTime() - DAY);
    expect(discountProblem({ percent: 10, startsAt: new Date(NOW.getTime() - 2 * DAY), endsAt: pastEnd, now: NOW })).toBe("ended");
  });
});

describe("localDateTime", () => {
  it("parses a datetime-local value and rejects blanks", () => {
    expect(localDateTime("2026-12-08T10:30")).toBeInstanceOf(Date);
    expect(localDateTime("")).toBeNull();
    expect(localDateTime("2026-12-08")).toBeNull();
  });
});

describe("changedStock", () => {
  it("sends only the variants whose stock changed", () => {
    const saved = [variant("a", 12), variant("b", 8)];
    expect(changedStock(saved, { a: 12, b: 3 })).toEqual([{ id: "b", stock: 3 }]);
  });

  it("sends nothing when no draft differs", () => {
    expect(changedStock([variant("a", 12)], { a: 12 })).toEqual([]);
  });
});

describe("tabCount", () => {
  const counts = { LIVE: 44, PAUSED: 1, TAKEN_DOWN: 1 };

  it("sums every status for the all tab and reads one status otherwise", () => {
    const [all, live, paused, deleted] = PRODUCT_TABS;
    expect(tabCount(all!, counts)).toBe(46);
    expect(tabCount(live!, counts)).toBe(44);
    expect(tabCount(paused!, counts)).toBe(1);
    expect(tabCount(deleted!, {})).toBe(0);
  });
});

describe("takedownReasonKey", () => {
  it("passes known codes through and folds unknown or missing ones to OTHER", () => {
    expect(takedownReasonKey("PRICING_ERROR")).toBe("PRICING_ERROR");
    expect(takedownReasonKey("SOMETHING_NEW")).toBe("OTHER");
    expect(takedownReasonKey(null)).toBe("OTHER");
  });
});
