import { describe, expect, it } from "vitest";
import { EMPTY_FILTERS, activeFilterCount, rememberSearch, toQuery } from "./searchFilters";

describe("toQuery", () => {
  it("omits defaults and sends cursor and facets only when given", () => {
    expect(toQuery(EMPTY_FILTERS)).toBe("limit=40");
    expect(toQuery({ ...EMPTY_FILTERS, q: "linen", sort: "POPULAR", size: "M", freeShipping: true }, "abc", true)).toBe(
      "limit=40&q=linen&sort=POPULAR&size=M&freeShipping=true&facets=true&cursor=abc",
    );
  });
});

describe("toQuery exact", () => {
  it("sends exact=true only when the shopper keeps their own spelling", () => {
    expect(toQuery({ ...EMPTY_FILTERS, q: "cardigen", exact: true })).toBe("limit=40&q=cardigen&exact=true");
    expect(toQuery({ ...EMPTY_FILTERS, q: "cardigen" })).toBe("limit=40&q=cardigen");
  });
});

describe("toQuery price and category", () => {
  it("sends the price band bounds and the category subtree", () => {
    expect(toQuery({ ...EMPTY_FILTERS, priceBand: 0 })).toBe("limit=40&maxPriceKrw=30000");
    expect(toQuery({ ...EMPTY_FILTERS, priceBand: 2 })).toBe("limit=40&minPriceKrw=50000&maxPriceKrw=100000");
    expect(toQuery({ ...EMPTY_FILTERS, priceBand: 3, categoryId: "c-1" })).toBe("limit=40&categoryId=c-1&minPriceKrw=100000");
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
    expect(activeFilterCount({ ...EMPTY_FILTERS, sort: "PRICE_ASC", color: "navy", freeShipping: true })).toBe(2);
  });

  it("counts a price band and a category as narrowing", () => {
    expect(activeFilterCount({ ...EMPTY_FILTERS, priceBand: 1, categoryId: "c-1" })).toBe(2);
  });
});
