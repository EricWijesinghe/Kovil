/** Seller center navigation model. Pure data and logic: no React, so it is unit-testable. */

/** Sidebar appears at this width and up; below it the seller screens render full width. */
export const SELLER_SHELL_BREAKPOINT = 1280;

/** Onboarding routes (S-01 apply, done, rejected, approved): shown without the sidebar. */
const BARE_SEGMENTS: readonly string[] = ["register", "onboarding", "payout-account"];

export interface SellerNavItem {
  /** Path under the (seller) group, "" for the seller home. */
  readonly path: string;
  /** i18n key for the item label. */
  readonly labelKey: string;
}

export interface SellerNavGroup {
  readonly titleKey: string;
  readonly items: readonly SellerNavItem[];
}

export const SELLER_NAV: readonly SellerNavGroup[] = [
  {
    titleKey: "sellerShell.group.overview",
    items: [
      { path: "", labelKey: "seller.dashboard" },
      { path: "dashboard", labelKey: "sellerDash.title" },
      { path: "notices", labelKey: "sellerNotices.title" },
    ],
  },
  {
    titleKey: "sellerShell.group.setup",
    items: [
      { path: "staff", labelKey: "sellerStaff.title" },
      { path: "integration", labelKey: "sellerIntegration.title" },
      { path: "money/payout-account", labelKey: "sellerMoney.openAccount" },
      { path: "withdraw", labelKey: "sellerWithdraw.title" },
    ],
  },
  {
    titleKey: "sellerShell.group.products",
    items: [
      { path: "products", labelKey: "seller.products" },
      { path: "products/new", labelKey: "seller.newProduct" },
      { path: "coupons", labelKey: "sellerCoupons.title" },
    ],
  },
  {
    titleKey: "sellerShell.group.orders",
    items: [
      { path: "orders", labelKey: "order.sellerOrders" },
      { path: "orders/cancel-requests", labelKey: "sellerCancel.title" },
      { path: "returns", labelKey: "sellerOps.returns.title" },
    ],
  },
  {
    titleKey: "sellerShell.group.chatClaims",
    items: [
      { path: "chat", labelKey: "sellerChat.threads" },
      { path: "qna", labelKey: "qna.title" },
      { path: "reviews", labelKey: "sellerOps.reviews.title" },
    ],
  },
  {
    titleKey: "sellerShell.group.revenue",
    items: [
      { path: "money/sales", labelKey: "sellerSales.title" },
      { path: "money", labelKey: "sellerMoney.title" },
      { path: "money/status", labelKey: "sellerMoney.openStatus" },
      { path: "notices", labelKey: "sellerNotices.title" },
    ],
  },
];

/** True when the route's segments (including the "(seller)" group) belong to an onboarding screen. */
export function isBareSellerRoute(segments: readonly string[]): boolean {
  return segments.some((segment) => BARE_SEGMENTS.includes(segment));
}

/** Path below "(seller)", e.g. ["(seller)", "money", "status"] -> "money/status". */
export function sellerSubPath(segments: readonly string[]): string {
  return segments.slice(1).join("/");
}

/**
 * The single nav path to highlight: the longest item path that equals the current path or is its parent,
 * so "money/status" lights up instead of "money" too. Returns null when nothing matches.
 */
export function activeSellerNavPath(segments: readonly string[], nav: readonly SellerNavGroup[] = SELLER_NAV): string | null {
  const current = sellerSubPath(segments);
  let best: string | null = null;
  for (const group of nav) {
    for (const { path } of group.items) {
      const matches = path === "" ? current === "" : current === path || current.startsWith(`${path}/`);
      if (matches && (best === null || path.length > best.length)) best = path;
    }
  }
  return best;
}

/** Sidebar is shown on wide screens, but never on onboarding routes. */
export function showSellerSidebar(width: number, segments: readonly string[]): boolean {
  return width >= SELLER_SHELL_BREAKPOINT && !isBareSellerRoute(segments);
}
