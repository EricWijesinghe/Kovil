/** Static `process.env.EXPO_PUBLIC_*` reads so Metro inlines them at build time. Trailing slashes are dropped. */
const trim = (v: string | undefined): string => (v ?? "").trim().replace(/\/+$/, "");

/** Staff API origin (the same API the console calls). Release builds fail at config load without it. */
export const API_BASE_URL = trim(process.env.EXPO_PUBLIC_API_URL);

/** Public web origin hosting the Turnstile bridge page (`/en/turnstile`), shared with the customer app. */
export const WEB_ORIGIN = trim(process.env.EXPO_PUBLIC_WEB_ORIGIN);

/** EAS project id of the Manager app; push registration stays off until it is set (EAS env of the Manager's own project). */
export const EAS_PROJECT_ID = (process.env.EXPO_PUBLIC_EAS_PROJECT_ID ?? "").trim();
