// ADR-063: en is the default; a stored explicit choice wins. Keys live in packages/i18n/locales.
import { isRtl, resolveDefaultLocale } from "../../../../packages/i18n/src/locale.mjs";

type Dict = Record<string, unknown>;

const modules = import.meta.glob<Dict>("../../../../packages/i18n/locales/*.json", { import: "default", eager: true });

const DICTS: Record<string, Dict> = Object.fromEntries(
  Object.entries(modules).map(([path, dict]) => [path.split("/").pop()!.replace(".json", ""), dict]),
);

export const resolveLocale = (stored: string | null | undefined): string => resolveDefaultLocale(stored);

export const LOCALE_STORAGE_KEY = "kovil.locale.v1";
/** All 21 shipped locales (ADR-029), sorted for a stable switcher order. */
export const LOCALES: readonly string[] = Object.keys(DICTS).sort();
export const initialLocale = (stored: string | null | undefined): string => resolveLocale(stored);

export const directionFor = (locale: string): "ltr" | "rtl" => (isRtl(locale) ? "rtl" : "ltr");

// en/ko store some keys flat ("dash.ordersToday"), other locales nest them ("dash": {...}); try both.
const lookup = (dict: Dict, key: string): string | undefined => {
  if (typeof dict[key] === "string") return dict[key] as string;
  const value = key.split(".").reduce<unknown>((node, part) => (node && typeof node === "object" ? (node as Dict)[part] : undefined), dict);
  return typeof value === "string" ? value : undefined;
};

/** ICU-lite: replaces {name} placeholders; missing args are left visible to expose bugs. */
export const format = (template: string, args: Record<string, string | number> = {}): string =>
  template.replace(/\{(\w+)\}/g, (match, name: string) => (name in args ? String(args[name]) : match));

export function translate(locale: string, key: string, args?: Record<string, string | number>): string {
  const raw = lookup(DICTS[locale] ?? {}, key) ?? lookup(DICTS.en ?? {}, key) ?? key;
  return format(raw, args);
}
