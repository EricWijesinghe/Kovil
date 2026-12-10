// ADR-029: en and ko are canonical; other locales fall back to en. Keys live in packages/i18n/locales.
type Dict = Record<string, unknown>;

// en and ko (canonical, plus their pending batches) ship eagerly; the other locales are lazy chunks (see ensureLocale).
const eagerModules = import.meta.glob<Dict>(
  ["../../../../packages/i18n/locales/{en,ko}.json", "../../../../packages/i18n/locales/pending/*.{en,ko}.json"],
  { import: "default", eager: true },
);
const lazyModules = import.meta.glob<Dict>("../../../../packages/i18n/locales/*.json", { import: "default" });

// Console-only keys (review, delete, fee table) live in packages/i18n/console so the customer bundle does not ship them.
const overlays = import.meta.glob<Dict>("../../../../packages/i18n/console/*.json", { import: "default", eager: true });

const fileName = (path: string): string => path.split("/").pop()!.replace(".json", "");

const isObject = (value: unknown): value is Dict => typeof value === "object" && value !== null && !Array.isArray(value);

/** Deep merge without mutating either side; overlay wins on leaf conflicts. */
const mergeDict = (base: Dict, overlay: Dict): Dict =>
  Object.fromEntries(
    [...new Set([...Object.keys(base), ...Object.keys(overlay)])].map((key) => {
      const b = base[key];
      const o = overlay[key];
      return [key, isObject(b) && isObject(o) ? mergeDict(b, o) : (o ?? b)];
    }),
  );

const OVERLAYS: Record<string, Dict> = Object.fromEntries(Object.entries(overlays).map(([path, dict]) => [fileName(path), dict]));

// Pending en/ko batches (feature keys) merge into their locale; otherwise those keys would show raw (P0-1).
const PENDING: Record<string, Dict> = {};
for (const [path, dict] of Object.entries(eagerModules)) {
  if (path.includes("/pending/")) PENDING[fileName(path).split(".").pop()!] = mergeDict(PENDING[fileName(path).split(".").pop()!] ?? {}, dict);
}

const buildDict = (name: string, base: Dict): Dict => {
  const withPending = mergeDict(base, PENDING[name] ?? {});
  return OVERLAYS[name] ? mergeDict(withPending, OVERLAYS[name]) : withPending;
};

const DICTS: Record<string, Dict> = {};
for (const [path, dict] of Object.entries(eagerModules)) {
  if (!path.includes("/pending/")) DICTS[fileName(path)] = buildDict(fileName(path), dict);
}

const RTL = new Set(["ar", "ur"]);

export const LOCALE_STORAGE_KEY = "kovil.locale.v1";
/** All 21 shipped locales (ADR-029), sorted for a stable switcher order. */
export const LOCALES: readonly string[] = Object.keys(lazyModules).map((path) => fileName(path)).sort();

/** Loads a non-en/ko dictionary chunk; callers await it before switching, so t() never sees a missing locale. */
export const ensureLocale = async (locale: string): Promise<void> => {
  const load = lazyModules[`../../../../packages/i18n/locales/${locale}.json`];
  if (DICTS[locale] || !load) return;
  DICTS[locale] = buildDict(locale, await load());
};

export const resolveLocale = (requested: string | undefined): string => {
  const base = (requested ?? "en").split("-")[0] ?? "en";
  return LOCALES.includes(requested ?? "") ? (requested as string) : LOCALES.includes(base) ? base : "en";
};

/** Planner design fix: the staff console opens in Korean on first visit; English stays one switch away. */
export const CONSOLE_DEFAULT_LOCALE = "ko";

/** First visit or unknown stored tag: the given fallback (en by default, never the browser language). */
export const initialLocale = (stored: string | null | undefined, fallback = "en"): string =>
  stored !== null && stored !== undefined && LOCALES.includes(stored) ? stored : fallback;

export const directionFor = (locale: string): "ltr" | "rtl" => (RTL.has(locale.split("-")[0] ?? "") ? "rtl" : "ltr");

// en/ko store some keys flat ("dash.ordersToday"), other locales nest them ("dash": {...}); try both.
const lookup = (dict: Dict, key: string): string | undefined => {
  if (typeof dict[key] === "string") return dict[key] as string;
  const value = key.split(".").reduce<unknown>((node, part) => (node && typeof node === "object" ? (node as Dict)[part] : undefined), dict);
  return typeof value === "string" ? value : undefined;
};

/** ICU-lite: replaces {name} and {{name}} placeholders (shared locale files use both); missing args stay visible. */
export const format = (template: string, args: Record<string, string | number> = {}): string =>
  template.replace(/\{\{(\w+)\}\}|\{(\w+)\}/g, (match, doubled: string | undefined, single: string | undefined) => {
    const name = doubled ?? single ?? "";
    return name in args ? String(args[name]) : match;
  });

export function translate(locale: string, key: string, args?: Record<string, string | number>): string {
  const raw = lookup(DICTS[locale] ?? {}, key) ?? lookup(DICTS.en ?? {}, key) ?? key;
  return format(raw, args);
}
