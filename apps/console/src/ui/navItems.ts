import { atLeast, SCREEN_MIN_ROLE, type Role, type ScreenKey } from "../auth/policy";
import type { IconName } from "./icons";

/** One sidebar link. `screen` drives role gating; `id` is unique even when two links share a screen. */
export interface NavItem {
  readonly id: string;
  readonly screen: ScreenKey;
  readonly icon: IconName;
  readonly to: string;
  readonly label: string;
}

/**
 * Prototype a-* sidebar, in order (kovil-mvp-prototype js/core.js ANAV). Ids follow the prototype.
 * 공지 (notice, mega, a-notices) belongs between 추천 설정 and 관리자 계정 once a notices route exists on main.
 */
export const PRIMARY_NAV = [
  { id: "dash", screen: "dashboard", icon: "grid", to: "/", label: "aNav.dash" },
  { id: "today", screen: "review", icon: "tag", to: "/products/today", label: "aNav.today" },
  { id: "seller", screen: "sellers", icon: "store", to: "/sellers", label: "aNav.sellers" },
  { id: "fee", screen: "fees", icon: "percent", to: "/fees", label: "aNav.fee" },
  { id: "coupon", screen: "coupons", icon: "ticket", to: "/coupons-points", label: "aNav.coupons" },
  { id: "order", screen: "orders", icon: "truck", to: "/orders", label: "aNav.invoice" },
  { id: "cs", screen: "chatEscalations", icon: "chat", to: "/chat/escalations", label: "aNav.chats" },
  { id: "fin", screen: "finance", icon: "refund", to: "/finance", label: "aNav.refunds" },
  { id: "comm", screen: "community", icon: "ootd", to: "/community", label: "aNav.community" },
  { id: "member", screen: "userLookup", icon: "users", to: "/user-lookup", label: "aNav.members" },
  { id: "reco", screen: "reco", icon: "settings", to: "/reco", label: "aNav.reco" },
  { id: "admins", screen: "adminAccounts", icon: "shield", to: "/admins", label: "aNav.admins" },
] as const satisfies readonly NavItem[];

/** Screens outside the prototype menu; kept reachable in the quieter 운영 도구 group. */
export const TOOLS_NAV = [
  { id: "review", screen: "review", icon: "tag", to: "/review", label: "o.reviewQueue" },
  { id: "sellerApplications", screen: "sellerApplications", icon: "user", to: "/seller-applications", label: "ops.apps.title" },
  { id: "support", screen: "support", icon: "chat", to: "/support", label: "support.queue.title" },
  { id: "returns", screen: "returns", icon: "refund", to: "/returns", label: "ret.title" },
  { id: "payouts", screen: "payouts", icon: "bank", to: "/payouts", label: "pay.title" },
  { id: "reviewReports", screen: "reviewReports", icon: "doc", to: "/review-reports", label: "ops.reports.title" },
  { id: "users", screen: "users", icon: "users", to: "/users", label: "o.users" },
  { id: "cms", screen: "cms", icon: "page", to: "/cms/pages", label: "gr.nav.cms" },
  { id: "funnel", screen: "funnel", icon: "filter", to: "/funnel", label: "an.title" },
  { id: "languages", screen: "languages", icon: "doc", to: "/languages", label: "lang.title" },
  { id: "deals", screen: "deals", icon: "percent", to: "/deals", label: "dealAdmin.title" },
  { id: "fraud", screen: "fraud", icon: "warn", to: "/fraud", label: "fraud.title" },
  { id: "trust", screen: "trust", icon: "shield", to: "/trust", label: "trust.title" },
  { id: "takedowns", screen: "takedowns", icon: "ban", to: "/trust/takedowns", label: "trust.takedowns.title" },
  { id: "media", screen: "media", icon: "image", to: "/media/moderation", label: "media.title" },
  { id: "opsBrief", screen: "opsBrief", icon: "mail", to: "/ops/brief", label: "ops.brief" },
  { id: "recon", screen: "recon", icon: "swap", to: "/recon-breaks", label: "recon.title" },
  { id: "audit", screen: "audit", icon: "doc", to: "/audit", label: "o.audit" },
  { id: "security", screen: "security", icon: "shield", to: "/security", label: "security.title" },
  { id: "settings", screen: "settings", icon: "settings", to: "/settings", label: "o.settings" },
  { id: "health", screen: "health", icon: "health", to: "/health", label: "health.title" },
  { id: "flags", screen: "flags", icon: "flag", to: "/flags", label: "flags.nav" },
] as const satisfies readonly NavItem[];

export const NAV: readonly NavItem[] = [...PRIMARY_NAV, ...TOOLS_NAV];

const mayOpen = (role: Role) => (n: NavItem) => atLeast(role, SCREEN_MIN_ROLE[n.screen]);

/** Nav items the role may open, per group; hidden items are also blocked by the route guard and Gate. */
export const visibleNav = (role: Role): { primary: NavItem[]; tools: NavItem[] } => ({
  primary: PRIMARY_NAV.filter(mayOpen(role)),
  tools: TOOLS_NAV.filter(mayOpen(role)),
});
