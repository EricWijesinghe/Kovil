export const WEB_ORIGIN = (process.env.EXPO_PUBLIC_WEB_ORIGIN ?? "").replace(/\/+$/, "");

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
