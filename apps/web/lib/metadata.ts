import type { Metadata } from "next";
import { CONTENT_LOCALES, type Locale } from "./locales";
import { SITE_NAME, SITE_URL } from "./site";

type PageMeta = { locale: Locale; path: string; title: string; description: string };

// hreflang only for locales with content; canonical is the per-locale path.
export function pageMetadata({ locale, path, title, description }: PageMeta): Metadata {
  const languages = Object.fromEntries(CONTENT_LOCALES.map((l) => [l, `${SITE_URL}/${l}${path}`]));
  return {
    title: `${title} · ${SITE_NAME}`,
    description,
    alternates: { canonical: `${SITE_URL}/${locale}${path}`, languages },
    openGraph: { title, description, siteName: SITE_NAME, type: "website" },
  };
}
