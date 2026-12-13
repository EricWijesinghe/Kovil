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

/** Optional buyer web origin for "소비자 화면 보기" links; null hides them rather than linking somewhere wrong. */
export function parseWebOrigin(raw: string | undefined): string | null {
  if (!raw) return null;
  try {
    const url = new URL(raw);
    return url.protocol === "https:" || url.hostname === "localhost" ? url.origin : null;
  } catch {
    return null;
  }
}

export const WEB_ORIGIN = parseWebOrigin(import.meta.env.VITE_WEB_ORIGIN);

/** Buyer product page, same path the app's share links use. */
export function buyerProductUrl(origin: string, productId: string): string {
  return `${origin}/en/products/${encodeURIComponent(productId)}`;
}
