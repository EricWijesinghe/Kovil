// Per-install identity and the "don't show today" flag. Web uses localStorage; native keeps it in memory for one run.
import { LAUNCH_OPT_OUT_STORE } from "./launchAdLogic";

const DEVICE_KEY = "kovil.launchAd.deviceId.v1";
const INSTALLED_KEY = "kovil.launchAd.installedAt.v1";

interface KeyValue {
  getItem(key: string): string | null;
  setItem(key: string, value: string): void;
}

// shortcut: native has no persistent KV dependency yet, so identity resets each app run; upgrade to AsyncStorage or expo-secure-store when added.
const memory = new Map<string, string>();
const memoryKv: KeyValue = {
  getItem: (k) => memory.get(k) ?? null,
  setItem: (k, v) => void memory.set(k, v),
};

const backing = (): KeyValue => (globalThis as { localStorage?: KeyValue }).localStorage ?? memoryKv;

function getOrCreate(key: string, create: () => string): string {
  const existing = backing().getItem(key);
  if (existing) return existing;
  const value = create();
  backing().setItem(key, value);
  return value;
}

export function launchIdentity(now: Date): { deviceId: string; installedAt: string } {
  return {
    deviceId: getOrCreate(DEVICE_KEY, () => globalThis.crypto.randomUUID()),
    installedAt: getOrCreate(INSTALLED_KEY, () => now.toISOString()),
  };
}

export const readHiddenKey = (): string | null => backing().getItem(LAUNCH_OPT_OUT_STORE);
export const writeHiddenKey = (key: string): void => backing().setItem(LAUNCH_OPT_OUT_STORE, key);
