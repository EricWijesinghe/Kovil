/**
 * Where the staff refresh token lives between launches. Production uses `secureVault` (Keychain / Android Keystore,
 * this device only, never in backups); tests use `memoryVault`.
 */
export interface RefreshVault {
  load(): Promise<string | null>;
  save(token: string): Promise<void>;
  clear(): Promise<void>;
}

export function memoryVault(initial: string | null = null): RefreshVault & { peek(): string | null } {
  let value = initial;
  return {
    load: async () => value,
    save: async (token) => {
      value = token;
    },
    clear: async () => {
      value = null;
    },
    peek: () => value,
  };
}
