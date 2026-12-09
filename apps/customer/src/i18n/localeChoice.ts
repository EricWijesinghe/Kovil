import { LOCALES, type Locale } from "./resolve";

export const LOCALE_STORAGE_KEY = "kovil.locale.v1";

interface KeyValue {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
}

// shortcut: native has no persistent KV dependency yet, so the choice lasts one app run and first-run onboarding repeats; upgrade to AsyncStorage or expo-secure-store when added.
const memory = new Map<string, string>();
const memoryStore: KeyValue = {
  getItem: (k) => memory.get(k) ?? null,
  setItem: (k, v) => void memory.set(k, v),
};

/** Web localStorage when present, otherwise an in-memory store (shared by locale and display prefs). */
export function backing(): KeyValue {
  return (globalThis as { localStorage?: KeyValue }).localStorage ?? memoryStore;
}

/** Only one of the 21 supported locales (ADR-029) is a valid stored choice; anything else is ignored. */
export function parseStoredLocale(raw: string | null): Locale | undefined {
  return LOCALES.find((l) => l === raw);
}

export const readStoredLocale = (): Locale | undefined => parseStoredLocale(backing().getItem(LOCALE_STORAGE_KEY));
export const writeStoredLocale = (locale: Locale): void => backing().setItem(LOCALE_STORAGE_KEY, locale);
