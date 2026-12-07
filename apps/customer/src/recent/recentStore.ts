import { parseLocalRecent, type LocalRecentEntry } from "./localRecent";

export const RECENT_STORAGE_KEY = "kovil.recentlyViewed.v1";

interface KeyValue {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
  removeItem(key: string): void;
}

// shortcut: native has no persistent KV dependency yet, so it falls back to in-memory (lasts one app run); upgrade to AsyncStorage or expo-secure-store when added.
const memory = new Map<string, string>();
const memoryStore: KeyValue = {
  getItem: (k) => memory.get(k) ?? null,
  setItem: (k, v) => void memory.set(k, v),
  removeItem: (k) => void memory.delete(k),
};

function backing(): KeyValue {
  const web = (globalThis as { localStorage?: KeyValue }).localStorage;
  return web ?? memoryStore;
}

export const readGuestRecent = (): LocalRecentEntry[] => parseLocalRecent(backing().getItem(RECENT_STORAGE_KEY));
export const writeGuestRecent = (list: readonly LocalRecentEntry[]): void =>
  backing().setItem(RECENT_STORAGE_KEY, JSON.stringify(list));
export const clearGuestRecent = (): void => backing().removeItem(RECENT_STORAGE_KEY);
