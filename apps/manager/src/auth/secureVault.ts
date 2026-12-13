import * as SecureStore from "expo-secure-store";
import type { RefreshVault } from "./refreshVault";

const KEY = "kovil.manager.staffRefresh";

// iOS: Keychain item readable only while unlocked and never migrated to another device (excluded from iCloud and
// iTunes/Finder backups). Android: Keystore-encrypted, and app backup is off (app.config `allowBackup: false`).
const OPTIONS: SecureStore.SecureStoreOptions = {
  keychainAccessible: SecureStore.WHEN_UNLOCKED_THIS_DEVICE_ONLY,
};

export const secureVault: RefreshVault = {
  load: () => SecureStore.getItemAsync(KEY, OPTIONS),
  save: (token) => SecureStore.setItemAsync(KEY, token, OPTIONS),
  clear: () => SecureStore.deleteItemAsync(KEY, OPTIONS),
};
