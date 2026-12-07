import type { Metadata } from "next";
import { CONTENT_LOCALES, DEFAULT_LOCALE, type Locale } from "./locales";
import { SITE_URL } from "./site";

// sitemaps.org limit per file; the sitemap index lists one entry per shard.
export const SITEMAP_MAX_URLS = 50_000;

export type SitemapType = "static" | "content" | "products";

const TYPES: readonly SitemapType[] = ["static", "content", "products"];
const SITEMAP_ID = /^(static|content|products)-([a-z]{2})-(\d+)$/;

export function sitemapId(type: SitemapType, locale: Locale, shard = 0): string {
  return `${type}-${locale}-${shard}`;
}

/** Pure: returns null for unknown types, non-published locales or malformed shard numbers. */
export function parseSitemapId(id: string): { type: SitemapType; locale: Locale; shard: number } | null {
  const match = SITEMAP_ID.exec(id);
  if (!match) return null;
  const [, type = "", locale = "", shard = ""] = match;
  const sitemapType = TYPES.find((t) => t === type);
  const sitemapLocale = CONTENT_LOCALES.find((l) => l === locale);
  if (!sitemapType || !sitemapLocale) return null;
  return { type: sitemapType, locale: sitemapLocale, shard: Number(shard) };
}

// Stable partition of product ids across sitemap shards (32-bit string hash).
export function shardOf(id: string, shards: number): number {
  let hash = 0;
  for (let i = 0; i < id.length; i += 1) hash = (Math.imul(hash, 31) + id.charCodeAt(i)) | 0;
  return Math.abs(hash) % shards;
}

/** Product shard count from env; raise it when a shard exceeds SITEMAP_MAX_URLS. */
export function productShardCount(raw = process.env.SITEMAP_PRODUCT_SHARDS): number {
  const parsed = Number(raw ?? "1");
  return Number.isInteger(parsed) && parsed >= 1 ? parsed : 1;
}

export function assertSitemapSize(count: number): void {
  if (count > SITEMAP_MAX_URLS) {
    throw new Error(`sitemap shard has ${count} URLs (max ${SITEMAP_MAX_URLS}); raise SITEMAP_PRODUCT_SHARDS`);
  }
}

/** hreflang map: published locales only, plus x-default pointing at the default locale. */
export function alternates(path: string): Record<string, string> {
  const languages: Record<string, string> = Object.fromEntries(
    CONTENT_LOCALES.map((l) => [l, `${SITE_URL}/${l}${path}`]),
  );
  languages["x-default"] = `${SITE_URL}/${DEFAULT_LOCALE}${path}`;
  return languages;
}

/** Non-production deploys (previews, staging) must never be indexed. Fail closed: unset means noindex. */
export function isProduction(): boolean {
  return process.env.SITE_ENV === "production";
}

export function verificationMeta(
  env: Record<string, string | undefined> = process.env,
): NonNullable<Metadata["verification"]> {
  const other: Record<string, string> = {};
  if (env.NAVER_SITE_VERIFICATION) other["naver-site-verification"] = env.NAVER_SITE_VERIFICATION;
  if (env.DAUM_SITE_VERIFICATION) other["daum-site-verification"] = env.DAUM_SITE_VERIFICATION;
  const google = env.GOOGLE_SITE_VERIFICATION;
  return { ...(google ? { google } : {}), other };
}
