/** Shape of GET /v1/ads/serve (openapi ServeResponse). Only BLOCK creatives render natively. */
export interface ServeResponse {
  serveId: string;
  kind: string;
  variant: string;
  payload: Record<string, unknown>;
}

export interface BannerCreative {
  serveId: string;
  headline: string;
  cta: string;
  imageUrl: string | null;
  ctaUrl: string | null;
}

/** Only https links leave the app; anything else is dropped rather than opened. */
export function safeHttpsUrl(value: unknown): string | null {
  if (typeof value !== "string") return null;
  try {
    return new URL(value).protocol === "https:" ? value : null;
  } catch {
    return null;
  }
}

/** Maps a served creative to a render model; null means show fallback art instead. */
export function toBanner(res: ServeResponse | undefined): BannerCreative | null {
  if (!res || res.kind !== "BLOCK") return null;
  const { headline, cta, imageUrl, ctaUrl } = res.payload;
  if (typeof headline !== "string" || headline.trim() === "") return null;
  return {
    serveId: res.serveId,
    headline,
    cta: typeof cta === "string" && cta.trim() !== "" ? cta : "",
    imageUrl: safeHttpsUrl(imageUrl),
    ctaUrl: safeHttpsUrl(ctaUrl),
  };
}
