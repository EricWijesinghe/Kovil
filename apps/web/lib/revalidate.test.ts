import { describe, expect, it } from "vitest";
import { LOCALES } from "./locales";
import { parseProductId, productPaths, secretMatches } from "./revalidate";

describe("secretMatches", () => {
  it("accepts only the exact secret", () => {
    expect(secretMatches("s3cret", "s3cret")).toBe(true);
    expect(secretMatches("s3creT", "s3cret")).toBe(false);
    expect(secretMatches("s3cre", "s3cret")).toBe(false);
    expect(secretMatches(null, "s3cret")).toBe(false);
  });

  it("fails closed when no secret is configured", () => {
    expect(secretMatches("", "")).toBe(false);
  });
});

describe("parseProductId", () => {
  it("accepts a plain id and rejects paths or junk", () => {
    expect(parseProductId({ productId: "0190a1b2-c3d4" })).toBe("0190a1b2-c3d4");
    expect(parseProductId({ productId: "../admin" })).toBeNull();
    expect(parseProductId({ productId: 7 })).toBeNull();
    expect(parseProductId(null)).toBeNull();
  });
});

describe("productPaths", () => {
  it("covers every locale", () => {
    expect(productPaths("p1")).toHaveLength(LOCALES.length);
    expect(productPaths("p1")[0]).toBe(`/${LOCALES[0]}/products/p1`);
  });
});
