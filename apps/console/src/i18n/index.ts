// ADR-029: en and ko are canonical; other locales fall back to en. Keys live in packages/i18n/locales.
type Dict = Record<string, unknown>;

const modules = import.meta.glob<Dict>("../../../../packages/i18n/locales/*.json", { import: "default", eager: true });

const DICTS: Record<string, Dict> = Object.fromEntries(
  Object.entries(modules).map(([path, dict]) => [path.split("/").pop()!.replace(".json", ""), dict]),
);

const RTL = new Set(["ar", "ur"]);

export const LOCALE_STORAGE_KEY = "kovil.locale.v1";
/** All 21 shipped locales (ADR-029), sorted for a stable switcher order. */
export const LOCALES: readonly string[] = Object.keys(DICTS).sort();

export const resolveLocale = (requested: string | undefined): string => {
  const base = (requested ?? "en").split("-")[0] ?? "en";
  return DICTS[requested ?? ""] ? (requested as string) : DICTS[base] ? base : "en";
};

/** Staff console opens in Korean on first visit (owner decision, design P4-2). Customer app keeps en. */
export const CONSOLE_DEFAULT_LOCALE = "ko";

/** First visit or unknown stored tag: the given fallback (en by default, never the browser language). */
export const initialLocale = (stored: string | null | undefined, fallback = "en"): string =>
  stored !== null && stored !== undefined && DICTS[stored] ? stored : fallback;

export const directionFor = (locale: string): "ltr" | "rtl" => (RTL.has(locale.split("-")[0] ?? "") ? "rtl" : "ltr");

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
