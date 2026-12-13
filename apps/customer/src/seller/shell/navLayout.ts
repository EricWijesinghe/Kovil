/**
 * Seller shell layout rules. No strings and no nav data, so the seller layout can import this without pulling
 * the nav labels into a chunk shared with the screens (check-web-bundle-budget).
 */

/** Sidebar appears at this width and up; below it the seller screens render full width. */
export const SELLER_SHELL_BREAKPOINT = 1280;

/** Onboarding routes (S-01 apply, done, rejected, approved): shown without the sidebar. */
const BARE_SEGMENTS: readonly string[] = ["register", "onboarding", "payout-account"];

/** True when the route's segments (including the "seller" segment) belong to an onboarding screen. */
export function isBareSellerRoute(segments: readonly string[]): boolean {
  return segments.some((segment) => BARE_SEGMENTS.includes(segment));
}

/** Path below "seller", e.g. ["seller", "money", "status"] -> "money/status". */
export function sellerSubPath(segments: readonly string[]): string {
  return segments.slice(1).join("/");
}

/** Sidebar is shown on wide screens, but never on onboarding routes. */
export function showSellerSidebar(width: number, segments: readonly string[]): boolean {
  return width >= SELLER_SHELL_BREAKPOINT && !isBareSellerRoute(segments);
}
