/** API base URL comes from the environment only (no hardcoded hosts). */
export const API_BASE_URL: string = (process.env.EXPO_PUBLIC_API_URL ?? "").replace(/\/+$/, "");
// Mock data only in dev: a release build without the URL fails closed instead of issuing mock sessions.
export const USE_MOCK: boolean = API_BASE_URL.length === 0 && __DEV__;
