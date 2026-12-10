/**
 * API base URL comes from the environment only (no hardcoded hosts). Dev: set EXPO_PUBLIC_API_URL to the stg API
 * URL (e.g. in .env.local). Release builds fail at config load without it (app.config.ts); requests fail closed here.
 */
export const API_BASE_URL: string = (process.env.EXPO_PUBLIC_API_URL ?? "").replace(/\/+$/, "");
