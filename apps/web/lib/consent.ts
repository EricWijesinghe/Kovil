export const CONSENT_KEY = "kovil.consent.v1";

export type Consent = { analytics: boolean; decidedAt: string };

export function parseConsent(raw: string | null): Consent | null {
  if (!raw) return null;
  try {
    const value = JSON.parse(raw) as Partial<Consent>;
    return typeof value.analytics === "boolean" && typeof value.decidedAt === "string"
      ? { analytics: value.analytics, decidedAt: value.decidedAt }
      : null;
  } catch {
    return null; // corrupt storage counts as no decision
  }
}

export const analyticsAllowed = (raw: string | null): boolean => parseConsent(raw)?.analytics === true;

export function serializeConsent(analytics: boolean, now: Date): string {
  return JSON.stringify({ analytics, decidedAt: now.toISOString() });
}
