import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import type { Locale } from "./locales";

type Tree = { [key: string]: string | Tree };

const flatten = (tree: Tree, prefix = ""): Record<string, string> =>
  Object.entries(tree).reduce<Record<string, string>>((acc, [key, value]) => {
    const path = `${prefix}${key}`;
    return typeof value === "string" ? { ...acc, [path]: value } : { ...acc, ...flatten(value, `${path}.`) };
  }, {});

// shortcut: only en and ko bundled; other locales fall back to en until their translations ship (ADR-029)
const MESSAGES: Partial<Record<Locale, Record<string, string>>> = {
  en: flatten(en),
  ko: flatten(ko),
};

export function t(locale: Locale, key: string, args: Record<string, string | number> = {}): string {
  const raw = MESSAGES[locale]?.[key] ?? MESSAGES.en?.[key] ?? key;
  return raw.replace(/\{(\w+)\}/g, (match, name: string) => (name in args ? String(args[name]) : match));
}
