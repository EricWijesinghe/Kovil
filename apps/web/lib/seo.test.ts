import { afterEach, describe, expect, it, vi } from "vitest";
import {
  alternates,
  assertSitemapSize,
  isProduction,
  parseSitemapId,
  productShardCount,
  SITEMAP_MAX_URLS,
  shardOf,
  sitemapId,
  verificationMeta,
} from "./seo";

afterEach(() => vi.unstubAllEnvs());

describe("parseSitemapId", () => {
  it("round-trips a generated id", () => {
    const parsed = parseSitemapId(sitemapId("products", "ko", 3));
    expect(parsed).toEqual({ type: "products", locale: "ko", shard: 3 });
  });

  it("rejects unpublished locales and unknown types", () => {
    expect(parseSitemapId("products-ja-0")).toBeNull();
    expect(parseSitemapId("orders-ko-0")).toBeNull();
    expect(parseSitemapId("../etc-ko-0")).toBeNull();
  });
});

describe("shardOf", () => {
  it("is stable and stays inside the shard range", () => {
    const shards = 7;
    const ids = Array.from({ length: 500 }, (_, i) => `p-${i}`);
    const buckets = ids.map((id) => shardOf(id, shards));
    expect(buckets.every((b) => b >= 0 && b < shards)).toBe(true);
    expect(buckets).toEqual(ids.map((id) => shardOf(id, shards)));
  });
});

describe("productShardCount", () => {
  it("falls back to 1 for missing or invalid values", () => {
    expect(productShardCount(undefined)).toBe(1);
    expect(productShardCount("0")).toBe(1);
    expect(productShardCount("2.5")).toBe(1);
    expect(productShardCount("abc")).toBe(1);
  });

  it("accepts a positive integer", () => {
    expect(productShardCount("12")).toBe(12);
  });
});

describe("assertSitemapSize", () => {
  it("allows exactly the 50k limit and throws above it", () => {
    expect(() => assertSitemapSize(SITEMAP_MAX_URLS)).not.toThrow();
    expect(() => assertSitemapSize(SITEMAP_MAX_URLS + 1)).toThrow(/raise SITEMAP_PRODUCT_SHARDS/);
  });
});

describe("alternates", () => {
  it("lists published locales and x-default only", () => {
    const languages = alternates("/products/p1");
    expect(Object.keys(languages).sort()).toEqual(["en", "ko", "x-default"]);
    expect(languages["x-default"]).toMatch(/\/ko\/products\/p1$/);
  });
});

describe("isProduction", () => {
  it("is false unless SITE_ENV is exactly production (fail closed)", () => {
    vi.stubEnv("SITE_ENV", "");
    expect(isProduction()).toBe(false);
    vi.stubEnv("SITE_ENV", "staging");
    expect(isProduction()).toBe(false);
    vi.stubEnv("SITE_ENV", "production");
    expect(isProduction()).toBe(true);
  });
});

describe("verificationMeta", () => {
  it("emits only tokens that are set", () => {
    const meta = verificationMeta({ NAVER_SITE_VERIFICATION: "n1", GOOGLE_SITE_VERIFICATION: undefined });
    expect(meta).toEqual({ other: { "naver-site-verification": "n1" } });
  });
});
