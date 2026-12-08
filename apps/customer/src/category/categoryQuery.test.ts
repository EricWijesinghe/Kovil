import { describe, expect, it } from "vitest";
import { EMPTY_FILTERS, SORT_OPTIONS } from "../search/searchFilters";
import { CATEGORY_SORTS, categoryProductsQuery } from "./categoryQuery";

describe("categoryProductsQuery", () => {
  it("adds categoryId to the search query and omits the default sort", () => {
    expect(categoryProductsQuery("c-1", EMPTY_FILTERS, null)).toBe("limit=40&facets=true&categoryId=c-1");
  });

  it("sends a non-default sort, filters and cursor alongside categoryId, without facets after page one", () => {
    const f = { ...EMPTY_FILTERS, sort: "PRICE_ASC" as const, size: "M", freeShipping: true };
    expect(categoryProductsQuery("c 1", f, "abc")).toBe(
      "limit=40&sort=PRICE_ASC&size=M&freeShipping=true&cursor=abc&categoryId=c%201",
    );
  });
});

describe("CATEGORY_SORTS", () => {
  it("offers every search sort value exactly once", () => {
    expect(CATEGORY_SORTS.map((s) => s.value).sort()).toEqual([...SORT_OPTIONS].sort());
  });
});
