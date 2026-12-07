import type { MetadataRoute } from "next";
import { getProductSummaries } from "@/lib/api";
import { CAMPAIGNS } from "@/content/campaigns";
import { CONTENT_LOCALES, type Locale } from "@/lib/locales";
import { SITE_URL } from "@/lib/site";

// Sharded per locale (FR-WEB-003): /sitemap.xml indexes /sitemap/<locale>.xml.
export const revalidate = 86400;

export function generateSitemaps() {
  return CONTENT_LOCALES.map((locale) => ({ id: locale }));
}

const staticPaths = (): string[] => [
  "",
  "/sell",
  "/blog",
  "/news",
  "/categories/clothing",
  ...CAMPAIGNS.map((c) => `/campaigns/${c.slug}`),
];

export default async function sitemap({ id }: { id: string }): Promise<MetadataRoute.Sitemap> {
  const locale = id as Locale;
  const products = await getProductSummaries();
  const paths = [...staticPaths(), ...products.map((p) => `/products/${encodeURIComponent(p.id)}`)];
  return paths.map((path) => ({
    url: `${SITE_URL}/${locale}${path}`,
    alternates: {
      languages: Object.fromEntries(CONTENT_LOCALES.map((l) => [l, `${SITE_URL}/${l}${path}`])),
    },
  }));
}
