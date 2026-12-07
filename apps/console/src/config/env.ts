export interface ConsoleEnv {
  readonly apiBase: string;
  /**
   * Separate eTLD+1 that serves marketing HTML (ADR-035). Optional: no console screen reads it yet,
   * so a missing value must not block the login screen (CI builds set only VITE_API_BASE_URL).
   */
  readonly adsOrigin: string | undefined;
}

const toOrigin = (name: string, raw: string | undefined): string => {
  if (!raw) throw new Error(`${name} is required`);
  try {
    return new URL(raw).origin;
  } catch {
    throw new Error(`${name} must be an absolute URL`);
  }
};

/** Fails fast at startup on missing or unsafe configuration. */
export function parseEnv(raw: Record<string, string | undefined>, consoleOrigin: string): ConsoleEnv {
  const apiBase = toOrigin("VITE_API_BASE_URL", raw.VITE_API_BASE_URL);
  const adsOrigin = raw.VITE_ADS_ORIGIN ? toOrigin("VITE_ADS_ORIGIN", raw.VITE_ADS_ORIGIN) : undefined;
  if (adsOrigin !== undefined && adsOrigin === consoleOrigin) {
    throw new Error("VITE_ADS_ORIGIN must differ from the console origin (ADR-035)");
  }
  return { apiBase, adsOrigin };
}
