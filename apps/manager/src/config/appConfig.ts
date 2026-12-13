import { createAppConfigClient } from "@kovil/config/app-config-client";
import type { AppConfig, AppConfigClient, KeyValueStore } from "@kovil/config/app-config-client";
import { API_BASE_URL } from "./env";

/** Native has no localStorage, so the stored copy lives in memory for the life of the process. */
export const memoryStore = (): KeyValueStore => {
  const map = new Map<string, string>();
  return {
    getItem: (key) => map.get(key) ?? null,
    setItem: (key, value) => {
      map.set(key, value);
    },
  };
};

/** One app-config client per base URL. Callers mount it once through AppConfigProvider. */
export function createAppConfig(baseUrl: string, storage: KeyValueStore | null = memoryStore()): AppConfigClient {
  return createAppConfigClient({ baseUrl, storage });
}

/** Shared app instance: same API base URL as the staff client (src/services.ts). */
export const appConfig: AppConfigClient = createAppConfig(API_BASE_URL);

/** Remote logo only when the developer marked it custom; null keeps the bundled KovilLogo. */
export const customLogoUrl = (config: AppConfig): string | null =>
  config.logo.custom && config.logo.url !== null ? config.logo.url : null;
