export interface ConsoleEnv {
  readonly apiBase: string;
}

/** Fails fast at startup on a missing or unsafe API base URL. */
export function parseEnv(raw: Record<string, string | undefined>): ConsoleEnv {
  if (!raw.VITE_API_BASE_URL) throw new Error("VITE_API_BASE_URL is required");
  try {
    return { apiBase: new URL(raw.VITE_API_BASE_URL).origin };
  } catch {
    throw new Error("VITE_API_BASE_URL must be an absolute URL");
  }
}
