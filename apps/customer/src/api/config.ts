/** API base URL comes from the environment only (no hardcoded hosts). */
export const API_BASE_URL: string = (process.env.EXPO_PUBLIC_API_URL ?? "").replace(/\/+$/, "");
// Demo mode (EXPO_PUBLIC_DEMO=1) serves fixtures for local and CI visual QA. It must never sit next to a real API.
export const DEMO: boolean = process.env.EXPO_PUBLIC_DEMO === "1";
if (DEMO && API_BASE_URL.length > 0) throw new Error("EXPO_PUBLIC_DEMO=1 must not be combined with EXPO_PUBLIC_API_URL");
// Mock data only in dev or demo: a release build without the URL fails closed instead of issuing mock sessions.
export const USE_MOCK: boolean = DEMO || (API_BASE_URL.length === 0 && __DEV__);
