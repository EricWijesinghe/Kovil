import { createAppConfigClient, type KeyValueStore } from "@kovil/config/app-config-client";
import { env } from "../api/instance";

/** localStorage when the browser allows it (private mode can throw); otherwise memory only. */
const browserStore = (): KeyValueStore | null => {
  try {
    return typeof localStorage === "undefined" ? null : localStorage;
  } catch {
    return null;
  }
};

/** Console copy of the public app-config (custom logo in the sidebar); bundled defaults until loaded. */
export const appConfigClient = createAppConfigClient({ baseUrl: env.apiBase, storage: browserStore() });
