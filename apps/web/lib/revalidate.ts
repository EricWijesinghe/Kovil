import { LOCALES } from "./locales";

const PRODUCT_ID = /^[A-Za-z0-9-]{1,64}$/;

/** Constant-time comparison so the secret cannot be guessed from response timing. */
export function secretMatches(presented: string | null, expected: string): boolean {
  if (!presented || !expected || presented.length !== expected.length) return false;
  let diff = 0;
  for (let i = 0; i < expected.length; i += 1) diff |= presented.charCodeAt(i) ^ expected.charCodeAt(i);
  return diff === 0;
}

/** Reads { productId } from the purge body; anything else is rejected. */
export function parseProductId(body: unknown): string | null {
  if (typeof body !== "object" || body === null) return null;
  const id = (body as { productId?: unknown }).productId;
  return typeof id === "string" && PRODUCT_ID.test(id) ? id : null;
}

/** Every localized product page for one product (ISR pages are per locale). */
export function productPaths(id: string): string[] {
  return LOCALES.map((locale) => `/${locale}/products/${id}`);
}
