/** Fails fast at startup on a missing or unsafe API base URL (same contract as apps/console). */
export function parseApiBase(raw: string | undefined): string {
  if (!raw) throw new Error("VITE_API_BASE_URL is required");
  try {
    return new URL(raw).origin;
  } catch {
    throw new Error("VITE_API_BASE_URL must be an absolute URL");
  }
}

export const API_BASE = parseApiBase(import.meta.env.VITE_API_BASE_URL);
