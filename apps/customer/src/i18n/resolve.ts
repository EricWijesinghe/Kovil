import { isRtl as sharedIsRtl, resolveDefaultLocale } from "@kovil/i18n/src/locale.mjs";

export type Dict = Record<string, string>;

/** ADR-029: 21 locales. RTL set drives logical layout and the `dir` attribute. */
export const LOCALES = [
  "en", "ko", "ne", "bn", "si", "ru", "uz", "ur", "hi", "zh-Hans", "vi", "th",
  "id", "tl", "km", "my", "mn", "ja", "kk", "ky", "ar",
] as const;
export type Locale = (typeof LOCALES)[number];
export const CANONICAL: Locale[] = ["en", "ko"];

export const isRtl = (locale: string): boolean => sharedIsRtl(locale);

/** ADR-063: the stored explicit choice, else en. Never the device locale. */
export const defaultLocale = (stored: string | null | undefined): Locale => resolveDefaultLocale(stored) as Locale;

/** Looks up key in locale, then en, then ko, then the key itself; replaces {arg} and {{arg}} placeholders (locale files use both forms). */
export function translate(dicts: Partial<Record<Locale, Dict>>, locale: Locale, key: string, args?: Record<string, string | number>): string {
  const raw = dicts[locale]?.[key] ?? dicts.en?.[key] ?? dicts.ko?.[key] ?? key;
  if (!args) return raw;
  return raw.replace(/\{\{(\w+)\}\}|\{(\w+)\}/g, (match, dbl: string | undefined, single: string | undefined) => {
    const name = dbl ?? single ?? "";
    return name in args ? String(args[name]) : match;
  });
}

}

/** Picks the first supported locale from a device list; falls back to en (ADR-029). */
export function pickLocale(preferred: readonly string[]): Locale {
  for (const tag of preferred) {
    const exact = LOCALES.find((l) => l.toLowerCase() === tag.toLowerCase());
    if (exact) return exact;
    const base = tag.split("-")[0]?.toLowerCase();
    const byBase = LOCALES.find((l) => l.toLowerCase() === base);
    if (byBase) return byBase;
  }
  return "en";
}

/** Looks up key in locale, then en, then ko, then the key itself; replaces {arg} and {{arg}} placeholders (locale files use both forms). */
export function translate(dicts: Partial<Record<Locale, Dict>>, locale: Locale, key: string, args?: Record<string, string | number>): string {
