import type { RefreshStore } from "./restore";

const KEY = "kovil.refreshToken";

/** Web keeps the refresh token in localStorage. Native uses refreshStore.native.ts (SecureStore), so web never bundles it. */
export const refreshStore: RefreshStore = {
  load: async () => globalThis.localStorage?.getItem(KEY) ?? null,
  save: async (token) => globalThis.localStorage?.setItem(KEY, token),
  clear: async () => globalThis.localStorage?.removeItem(KEY),
};
