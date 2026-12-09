import { describe, expect, it } from "vitest";
import { EMPTY_FILTERS, SORT_OPTIONS } from "../search/searchFilters";
import { CATEGORY_SORTS, PRICE_BANDS, categoryProductsQuery } from "./categoryQuery";

describe("categoryProductsQuery", () => {
  it("adds categoryId to the search query and omits the default sort", () => {
    expect(categoryProductsQuery("c-1", EMPTY_FILTERS, null)).toBe(
      "limit=40&sort=RELEVANCE&facets=true&categoryId=c-1",
    );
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

describe("category sort options", () => {
  it("offers the six prototype sorts, Most reviews last", () => {
    expect(CATEGORY_SORTS.map((s) => s.value)).toEqual([
      "RELEVANCE",
      "NEWEST",
      "POPULAR",
      "PRICE_ASC",
      "PRICE_DESC",
      "REVIEWS",
    ]);
  });

  it("always sends the sort explicitly so Recommended is not the bare newest default", () => {
    expect(categoryProductsQuery("c-1", EMPTY_FILTERS, "abc")).toBe(
      "limit=40&sort=RELEVANCE&cursor=abc&categoryId=c-1",
    );
  });
});

describe("PRICE_BANDS", () => {
  it("covers the price line without gaps or overlaps", () => {
    const [under, middle, over] = PRICE_BANDS;
    expect(under?.maxPriceKrw).toBe(49_999);
    expect(middle?.minPriceKrw).toBe(50_000);
    expect(middle?.maxPriceKrw).toBe(100_000);
    expect(over?.minPriceKrw).toBe(100_001);
    expect(over?.maxPriceKrw).toBeUndefined();
  });
});
