import { describe, expect, it } from "vitest";
import { EMPTY_FILTERS, PRICE_BANDS, activeFilterCount, isSameBand, rememberSearch, togglePriceBand, toQuery, withMySize } from "./searchFilters";

describe("toQuery", () => {
  it("omits defaults and sends cursor and facets only when given", () => {
    expect(toQuery(EMPTY_FILTERS)).toBe("limit=40");
    expect(
      toQuery({ ...EMPTY_FILTERS, q: "linen", sort: "POPULAR", size: "M", freeShipping: true }, "abc", true),
    ).toBe("limit=40&q=linen&sort=POPULAR&size=M&freeShipping=true&facets=true&cursor=abc");
  });
});

describe("toQuery exact", () => {
  it("sends exact=true only when the shopper keeps their own spelling", () => {
    expect(toQuery({ ...EMPTY_FILTERS, q: "cardigen", exact: true })).toBe("limit=40&q=cardigen&exact=true");
    expect(toQuery({ ...EMPTY_FILTERS, q: "cardigen" })).toBe("limit=40&q=cardigen");
  });
});

describe("rememberSearch", () => {
  it("puts the newest term first without repeats and caps the list", () => {
    expect(rememberSearch(["a", "b"], " b ")).toEqual(["b", "a"]);
    expect(rememberSearch(["a"], "   ")).toEqual(["a"]);
    const full = ["1", "2", "3", "4", "5", "6", "7", "8"];
    expect(rememberSearch(full, "new")).toHaveLength(8);
    expect(rememberSearch(full, "new")[0]).toBe("new");
  });
});

describe("activeFilterCount", () => {
  it("counts narrowing filters but not sort", () => {
    expect(
      activeFilterCount({ ...EMPTY_FILTERS, sort: "PRICE_ASC", color: "navy", freeShipping: true }),
    ).toBe(2);
  });
});

describe("price and review filters", () => {
  it("sends price bounds and counts them as one narrowing filter", () => {
    const f = { ...EMPTY_FILTERS, minPriceKrw: 50000, maxPriceKrw: 100000 };
    expect(toQuery(f)).toBe("limit=40&minPriceKrw=50000&maxPriceKrw=100000");
    expect(activeFilterCount(f)).toBe(1);
    expect(activeFilterCount({ ...EMPTY_FILTERS, maxPriceKrw: 49999 })).toBe(1);
  });

  it("sends the REVIEWS sort like any non-default sort", () => {
    expect(toQuery({ ...EMPTY_FILTERS, sort: "REVIEWS" })).toBe("limit=40&sort=REVIEWS");
  });
});

describe("price, category and My size filters", () => {
  it("sends price bounds and category only when set", () => {
    expect(toQuery({ ...EMPTY_FILTERS, minPriceKrw: 30000, maxPriceKrw: 50000, categoryId: "c-9" })).toBe(
      "limit=40&categoryId=c-9&minPriceKrw=30000&maxPriceKrw=50000",
    );
    expect(toQuery({ ...EMPTY_FILTERS, minPriceKrw: 100000 })).toBe("limit=40&minPriceKrw=100000");
  });

  it("counts price and category as narrowing filters", () => {
    expect(activeFilterCount({ ...EMPTY_FILTERS, minPriceKrw: 100000, categoryId: "c-9" })).toBe(2);
  });

  it("matches a price band exactly", () => {
    expect(isSameBand(PRICE_BANDS[1]!, { ...EMPTY_FILTERS, minPriceKrw: 30000, maxPriceKrw: 50000 })).toBe(true);
    expect(isSameBand(PRICE_BANDS[1]!, { ...EMPTY_FILTERS, maxPriceKrw: 50000 })).toBe(false);
  });

  it("toggles a price band on, switches to another, and clears it", () => {
    const on = togglePriceBand(EMPTY_FILTERS, PRICE_BANDS[2]!);
    expect(on).toMatchObject({ minPriceKrw: 50000, maxPriceKrw: 100000 });
    expect(togglePriceBand(on, PRICE_BANDS[3]!)).toMatchObject({ minPriceKrw: 100000, maxPriceKrw: undefined });
    expect(togglePriceBand(on, PRICE_BANDS[2]!)).toMatchObject({ minPriceKrw: undefined, maxPriceKrw: undefined });
  });

  it("applies the survey size as default My size only when no size is chosen", () => {
    expect(withMySize(EMPTY_FILTERS, "M").size).toBe("M");
    expect(withMySize({ ...EMPTY_FILTERS, size: "L" }, "M").size).toBe("L");
    expect(withMySize(EMPTY_FILTERS, null).size).toBeUndefined();
  });
});
