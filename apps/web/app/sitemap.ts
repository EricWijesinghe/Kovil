import type { MetadataRoute } from "next";
import { notFound } from "next/navigation";
import { getProductIdsInShard } from "@/lib/api";
import { CAMPAIGNS } from "@/content/campaigns";
import { loadPosts } from "@/lib/content";
import { CONTENT_LOCALES, type Locale } from "@/lib/locales";
import { SITE_URL } from "@/lib/site";
import { alternates, assertSitemapSize, parseSitemapId, productShardCount, sitemapId, type SitemapType } from "@/lib/seo";

// Sharded by type, locale and product shard (FR-WEB-003): /sitemap.xml indexes /sitemap/<type>-<locale>-<shard>.xml.
export const revalidate = 86400;

export function generateSitemaps() {
  const shards = productShardCount();
  return CONTENT_LOCALES.flatMap((locale) => [
    { id: sitemapId("static", locale) },
    { id: sitemapId("content", locale) },
    ...Array.from({ length: shards }, (_, shard) => ({ id: sitemapId("products", locale, shard) })),
  ]);
}

const STATIC_PATHS = ["", "/sell", "/blog", "/news", "/categories/clothing"];

async function pathsFor(type: SitemapType, locale: Locale, shard: number): Promise<string[]> {
  if (type === "static") return [...STATIC_PATHS, ...CAMPAIGNS.map((c) => `/campaigns/${c.slug}`)];
  if (type === "content") {
    const blog = await loadPosts("blog", locale);
    const news = await loadPosts("news", locale);
    return [...blog.map((p) => `/blog/${p.slug}`), ...news.map((p) => `/news/${p.slug}`)];
  }
  const ids = await getProductIdsInShard(shard, productShardCount());
  return ids.map((id) => `/products/${encodeURIComponent(id)}`);
}

export default async function sitemap({ id }: { id: string }): Promise<MetadataRoute.Sitemap> {
  const parsed = parseSitemapId(id);
  if (!parsed) notFound();
  const paths = await pathsFor(parsed.type, parsed.locale, parsed.shard);
  assertSitemapSize(paths.length);
  return paths.map((path) => ({
    url: `${SITE_URL}/${parsed.locale}${path}`,
    alternates: { languages: alternates(path) },
  }));
}
