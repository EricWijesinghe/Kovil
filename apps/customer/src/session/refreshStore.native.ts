import * as SecureStore from "expo-secure-store";
import type { RefreshStore } from "./restore";

const KEY = "kovil.refreshToken";

/** Native refresh token lives in the Keychain/Keystore via SecureStore (P0-8). */
export const refreshStore: RefreshStore = {
  load: () => SecureStore.getItemAsync(KEY),
  save: (token) => SecureStore.setItemAsync(KEY, token),
  clear: () => SecureStore.deleteItemAsync(KEY),
};
