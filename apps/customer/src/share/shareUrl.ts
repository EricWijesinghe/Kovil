/** Resolves the public web origin: the configured one, else the page origin when running as the mobile web app. */
export function resolveWebOrigin(configured: string, pageOrigin: string | undefined): string {
  const fromConfig = configured.replace(/\/+$/, "");
  return fromConfig || (pageOrigin ?? "").replace(/\/+$/, "");
}

export const WEB_ORIGIN = resolveWebOrigin(
  process.env.EXPO_PUBLIC_WEB_ORIGIN ?? "",
  typeof window !== "undefined" ? window.location.origin : undefined,
);

export interface ShareUrlInput {
  webOrigin: string;
  locale: string;
  productId: string;
  referralCode?: string | undefined;
}

/** Canonical web product URL (carries the per-product OG tags), with ?ref= only when the sharer has a referral code. */
export function buildShareUrl({ webOrigin, locale, productId, referralCode }: ShareUrlInput): string {
  const base = `${webOrigin.replace(/\/+$/, "")}/${encodeURIComponent(locale)}/products/${encodeURIComponent(productId)}`;
  return referralCode ? `${base}?ref=${encodeURIComponent(referralCode)}` : base;
}
