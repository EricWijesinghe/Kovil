// Mirrors the 21 files in packages/i18n/locales (ADR-029).
export const LOCALES = [
  "ar", "bn", "en", "hi", "id", "ja", "kk", "km", "ko", "ky", "mn",
  "my", "ne", "ru", "si", "th", "tl", "ur", "uz", "vi", "zh-Hans",
] as const;

export type Locale = (typeof LOCALES)[number];

export const DEFAULT_LOCALE: Locale = "en";

// hreflang and sitemap entries only for locales with published content (ADR-007 rev.1).
export const CONTENT_LOCALES: readonly Locale[] = ["en", "ko"];

const RTL_LOCALES: ReadonlySet<string> = new Set(["ar", "ur"]);

export function isLocale(value: string): value is Locale {
  return (LOCALES as readonly string[]).includes(value);
}

export function textDirection(locale: Locale): "rtl" | "ltr" {
  return RTL_LOCALES.has(locale) ? "rtl" : "ltr";
}

const baseOf = (tag: string): string => (tag.split("-")[0] ?? "").toLowerCase();

export function negotiateLocale(acceptLanguage: string | null): Locale {
  if (!acceptLanguage) return DEFAULT_LOCALE;
  for (const part of acceptLanguage.split(",")) {
    const tag = (part.split(";")[0] ?? "").trim();
    if (!tag) continue;
    if (isLocale(tag)) return tag;
    const match = LOCALES.find((l) => baseOf(l) === baseOf(tag));
    if (match) return match;
  }
  return DEFAULT_LOCALE;
}
