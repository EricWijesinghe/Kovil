/** Seller center navigation model. Pure data and logic: no React, so it is unit-testable. */

import { sellerSubPath } from "./navLayout";

export { SELLER_SHELL_BREAKPOINT, isBareSellerRoute, sellerSubPath, showSellerSidebar } from "./navLayout";

export interface SellerNavItem {
  /** Path under the seller segment, "" for the seller home. */
  readonly path: string;
  /** i18n key for the item label. */
  readonly labelKey: string;
  /** Company plan phase-2 feature (seller coupons, solution integration): shown only when the flag is on. */
  readonly phase2?: true;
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
    ],
  },
  {
    titleKey: "sellerShell.group.setup",
    items: [
      { path: "store", labelKey: "sellerStore.title" },
      { path: "staff", labelKey: "sellerStaff.title" },
      { path: "integration", labelKey: "sellerIntegration.title", phase2: true },
      { path: "money/payout-account", labelKey: "sellerMoney.openAccount" },
      { path: "withdraw", labelKey: "sellerWithdraw.title" },
    ],
  },
  {
    titleKey: "sellerShell.group.products",
    items: [
      { path: "products", labelKey: "seller.products" },
      { path: "products/new", labelKey: "seller.newProduct" },
      { path: "coupons", labelKey: "sellerCoupons.title", phase2: true },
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

/** Public feature flag (GET /v1/config/public) that turns on the phase-2 seller sections. Off when absent. */
export const SELLER_PHASE2_FLAG = "seller.phase2";

/** The nav without phase-2 items unless the flag is on; groups left empty are dropped. Returns new arrays. */
export function visibleSellerNav(phase2: boolean, nav: readonly SellerNavGroup[] = SELLER_NAV): readonly SellerNavGroup[] {
  return nav
    .map((group) => ({ ...group, items: group.items.filter((item) => phase2 || !item.phase2) }))
    .filter((group) => group.items.length > 0);
}
