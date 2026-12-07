import { describe, expect, it } from "vitest";
import { EMPTY_FILTERS, activeFilterCount, toQuery } from "./searchFilters";

describe("toQuery", () => {
  it("omits defaults and sends cursor and facets only when given", () => {
    expect(toQuery(EMPTY_FILTERS)).toBe("limit=40");
    expect(toQuery({ ...EMPTY_FILTERS, q: "linen", sort: "POPULAR", size: "M", freeShipping: true }, "abc", true)).toBe(
      "limit=40&q=linen&sort=POPULAR&size=M&freeShipping=true&facets=true&cursor=abc",
    );
  });
});

describe("activeFilterCount", () => {
  it("counts narrowing filters but not sort", () => {
    expect(activeFilterCount({ ...EMPTY_FILTERS, sort: "PRICE_ASC", color: "navy", freeShipping: true })).toBe(2);
  });
});
