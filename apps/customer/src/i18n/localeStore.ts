import type { Locale } from "./resolve";

export const LOCALE_STORAGE_KEY = "kovil.locale.v1";

interface KeyValue {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
}

// shortcut: native has no persistent KV dependency yet, so the choice lasts one app run; upgrade to AsyncStorage or expo-secure-store when added.
const memory = new Map<string, string>();
const memoryStore: KeyValue = {
  getItem: (k) => memory.get(k) ?? null,
  setItem: (k, v) => void memory.set(k, v),
};

export function backing(): KeyValue {
  const web = (globalThis as { localStorage?: KeyValue }).localStorage;
  return web ?? memoryStore;
}

export const readStoredLocale = (): string | null => backing().getItem(LOCALE_STORAGE_KEY);
export const writeStoredLocale = (locale: Locale): void => backing().setItem(LOCALE_STORAGE_KEY, locale);
