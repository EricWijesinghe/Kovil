/** Public setting key that carries the Toss client key (publishable, served by /v1/config/public). */
export const TOSS_CLIENT_KEY_SETTING = "integrations.toss.client_key";

/**
 * Runtime public config first, build config second, server checkout param last. Throws when none is set,
 * so the pay button fails loudly instead of opening the SDK with an empty key.
 */
export function pickTossClientKey(runtime: unknown, build: string, server?: string): string {
  for (const candidate of [runtime, build, server]) {
    if (typeof candidate === "string" && candidate.trim() !== "") return candidate.trim();
  }
  throw new Error("TOSS_CLIENT_KEY_MISSING");
}
