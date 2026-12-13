import { atLeast, SCREEN_MIN_ROLE, type Role, type ScreenKey } from "../auth/policy";
import type { IconName } from "./icons";

export const NAV = [
  { key: "dashboard", icon: "grid", to: "/", label: "o.dashboard" },
  { key: "review", icon: "tag", to: "/review", label: "o.reviewQueue" },
  { key: "sellers", icon: "store", to: "/sellers", label: "o.sellers" },
  { key: "fees", icon: "percent", to: "/fees", label: "fees.title" },
  { key: "coupons", icon: "ticket", to: "/coupons-points", label: "couponsPoints.title" },
  { key: "orders", icon: "box", to: "/orders", label: "o.orders" },
  { key: "support", icon: "chat", to: "/support", label: "support.queue.title" },
  { key: "returns", icon: "refund", to: "/returns", label: "ret.title" },
  { key: "payouts", icon: "bank", to: "/payouts", label: "pay.title" },
  { key: "reviewReports", icon: "doc", to: "/review-reports", label: "ops.reports.title" },
  { key: "users", icon: "users", to: "/users", label: "o.users" },
  { key: "reco", icon: "filter", to: "/reco", label: "recoAdmin.title" },
  { key: "adminAccounts", icon: "user", to: "/admins", label: "adminAccounts.title" },
  { key: "community", icon: "chat", to: "/community", label: "cmod.title" },
  { key: "sellerApplications", icon: "user", to: "/seller-applications", label: "ops.apps.title" },
  { key: "cms", icon: "page", to: "/cms/pages", label: "gr.nav.cms" },
  { key: "finance", icon: "chart", to: "/finance", label: "fin.title" },
  { key: "funnel", icon: "filter", to: "/funnel", label: "an.title" },
  { key: "languages", icon: "doc", to: "/languages", label: "lang.title" },
  { key: "audit", icon: "doc", to: "/audit", label: "o.audit" },
  { key: "recon", icon: "swap", to: "/recon-breaks", label: "recon.title" },
  { key: "flags", icon: "flag", to: "/flags", label: "flags.nav" },
  { key: "deals", icon: "percent", to: "/deals", label: "dealAdmin.title" },
  { key: "fraud", icon: "warn", to: "/fraud", label: "fraud.title" },
  { key: "opsBrief", icon: "mail", to: "/ops/brief", label: "ops.brief" },
  { key: "trust", icon: "shield", to: "/trust", label: "trust.title" },
  { key: "takedowns", icon: "ban", to: "/trust/takedowns", label: "trust.takedowns.title" },
  { key: "media", icon: "image", to: "/media/moderation", label: "media.title" },
  { key: "userLookup", icon: "search", to: "/user-lookup", label: "lookup.title" },
  { key: "chatEscalations", icon: "alert", to: "/chat/escalations", label: "chatDeadline.navLabel" },
  { key: "settings", icon: "settings", to: "/settings", label: "o.settings" },
  { key: "health", icon: "health", to: "/health", label: "health.title" },
  { key: "security", icon: "shield", to: "/security", label: "security.title" },
  { key: "devIntegrations", icon: "settings", to: "/developer/integrations", label: "dev.nav.integrations" },
  { key: "branding", icon: "image", to: "/developer/branding", label: "dev.nav.branding" },
  { key: "devAudit", icon: "doc", to: "/developer/audit", label: "dev.nav.audit" },
] as const satisfies readonly { key: ScreenKey; to: string; label: string; icon: IconName }[];

/** Nav items the role may open; hidden items are also blocked by Gate. */
export const visibleNav = (role: Role) => NAV.filter((n) => atLeast(role, SCREEN_MIN_ROLE[n.key]));
