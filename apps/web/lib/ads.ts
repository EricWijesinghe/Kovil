import { apiBase, isApiConfigured } from "./api";
import type { Locale } from "./locales";
import { httpsUrl } from "./safe-body";

// Contract: packages/api/openapi.yaml schema ServeResponse (/v1/ads/serve). HTML renders only inside the sandboxed frame.
export type ServedBlock = { kind: "BLOCK"; headline: string; cta: string; ctaUrl: string; imageUrl: string | null };
export type ServedHtml = { kind: "HTML"; html: string };
export type Served = ServedBlock | ServedHtml;

const isRecord = (value: unknown): value is Record<string, unknown> =>
  typeof value === "object" && value !== null && !Array.isArray(value);

/** Pure: validates the untrusted serve payload; unknown kinds and bad URLs yield null. */
export function toServed(raw: unknown): Served | null {
  if (!isRecord(raw) || !isRecord(raw.payload)) return null;
  const payload = raw.payload;
  if (raw.kind === "HTML") return typeof payload.html === "string" ? { kind: "HTML", html: payload.html } : null;
  if (raw.kind !== "BLOCK") return null;
  const ctaUrl = httpsUrl(payload.ctaUrl);
  if (typeof payload.headline !== "string" || typeof payload.cta !== "string" || !ctaUrl) return null;
  return { kind: "BLOCK", headline: payload.headline, cta: payload.cta, ctaUrl, imageUrl: httpsUrl(payload.imageUrl) };
}

// anonId is fresh per render until consent-backed frequency capping exists.
export async function serveCampaignLanding(locale: Locale): Promise<Served | null> {
  if (!isApiConfigured()) return null;
  const query = new URLSearchParams({ placement: "CAMPAIGN_LANDING", locale, anonId: crypto.randomUUID() });
  const res = await fetch(`${apiBase()}/v1/ads/serve?${query.toString()}`, { cache: "no-store" });
  // 204 (no eligible creative), 429 and other failures fall back to the static creative: ads never break the page.
  if (res.status === 204 || !res.ok) return null;
  return toServed(await res.json());
}
