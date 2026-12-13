import { createAppConfigClient } from "@kovil/config/app-config-client";
import type { AppConfig, AppConfigClient, KeyValueStore } from "@kovil/config/app-config-client";

/** localStorage keeps the last good copy across visits; absent storage means in-memory only. */
export const sellerStorage = (): KeyValueStore | null =>
  typeof localStorage === "undefined"
    ? null
    : { getItem: (key) => localStorage.getItem(key), setItem: (key, value) => localStorage.setItem(key, value) };

/** One app-config client for the seller center, mounted once at the app root. */
export function createSellerAppConfig(baseUrl: string, storage: KeyValueStore | null = sellerStorage()): AppConfigClient {
  return createAppConfigClient({ baseUrl, storage });
}

/** Remote logo only when the developer marked it custom; null keeps the bundled wordmark. */
export const customLogoUrl = (config: AppConfig): string | null =>
  config.logo.custom && config.logo.url !== null ? config.logo.url : null;
