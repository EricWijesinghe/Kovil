// ADR-063: English is the default UI locale. A stored explicit choice wins; navigator.language is never read here.
export const LOCALES = [
  "en", "ko", "ne", "bn", "si", "ru", "uz", "ur", "hi", "zh-Hans", "vi", "th",
  "id", "tl", "km", "my", "mn", "ja", "kk", "ky", "ar",
];
export const DEFAULT_LOCALE = "en";
export const LOCALE_STORAGE_KEY = "kovil.locale";
const RTL = new Set(["ar", "ur"]);

/** Stored choice (exact tag, else base language) when supported; otherwise en. */
export function resolveDefaultLocale(stored) {
  if (typeof stored !== "string") return DEFAULT_LOCALE;
  const tag = stored.trim().toLowerCase();
  const exact = LOCALES.find((l) => l.toLowerCase() === tag);
  if (exact) return exact;
  const base = tag.split("-")[0];
  return LOCALES.find((l) => l.toLowerCase() === base) ?? DEFAULT_LOCALE;
}

export const isRtl = (locale) => RTL.has(String(locale).split("-")[0]);

/** Reads the explicit choice; storage is absent on native and in private modes, so that case means no choice (en). */
export function readStoredLocale(storage = globalThis.localStorage) {
  try {
    return storage?.getItem(LOCALE_STORAGE_KEY) ?? null;
  } catch {
    return null;
  }
}

export function storeLocale(locale, storage = globalThis.localStorage) {
  storage?.setItem(LOCALE_STORAGE_KEY, resolveDefaultLocale(locale));
}
