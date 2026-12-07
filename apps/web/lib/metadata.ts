import type { Metadata } from "next";
import type { Locale } from "./locales";
import { alternates, isProduction } from "./seo";
import { SITE_NAME, SITE_URL } from "./site";

type PageMeta = { locale: Locale; path: string; title: string; description: string };

// hreflang only for published locales (see seo.alternates); canonical is the per-locale path.
export function pageMetadata({ locale, path, title, description }: PageMeta): Metadata {
  const indexable = isProduction();
  const url = `${SITE_URL}/${locale}${path}`;
  return {
    title: `${title} · ${SITE_NAME}`,
    description,
    alternates: { canonical: url, languages: alternates(path) },
    robots: { index: indexable, follow: indexable },
    openGraph: { title, description, url, siteName: SITE_NAME, type: "website" },
    twitter: { card: "summary_large_image", title, description },
  };
}
