import { describe, expect, it } from "vitest";
import { parseSearchParams, searchPath } from "./search";

describe("parseSearchParams", () => {
  it("keeps valid values and drops unknown sort and bad prices", () => {
    const parsed = parseSearchParams({ q: "  linen  ", sort: "RANDOM", minPriceKrw: "12a", maxPriceKrw: "30000", freeShipping: "true" });
    expect(parsed).toEqual({ q: "linen", sort: undefined, minPriceKrw: undefined, maxPriceKrw: 30000, freeShipping: true });
  });

  it("truncates an oversized query to the contract maximum", () => {
    expect(parseSearchParams({ q: "가".repeat(200) }).q?.length).toBe(100);
  });
});

describe("searchPath", () => {
  it("serialises only set filters and the page size", () => {
    expect(searchPath({ q: "shirt", sort: "POPULAR", freeShipping: false })).toBe("/v1/products?limit=40&q=shirt&sort=POPULAR");
  });
});
