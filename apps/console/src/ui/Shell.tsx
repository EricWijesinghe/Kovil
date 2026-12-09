import { Link, Outlet, useRouterState } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { atLeast, SCREEN_MIN_ROLE, type Role, type ScreenKey } from "../auth/policy";
import { api } from "../api/instance";
import type { Me } from "../api/types";
import { t } from "../i18n/useT";
import { Badge, Button } from "./primitives";
import { DemoRoleSwitch } from "../demo/RoleSwitch";
import { AdminChip } from "./AdminChip";
import { Icon, type IconName } from "./icons";

const NAV = [
  { key: "dashboard", icon: "grid", to: "/", label: "o.dashboard" },
  { key: "review", icon: "tag", to: "/review", label: "o.reviewQueue" },
  { key: "reviewReports", icon: "doc", to: "/review-reports", label: "ops.reports.title" },
  { key: "sellers", icon: "store", to: "/sellers", label: "o.sellers" },
  { key: "sellerApplications", icon: "user", to: "/seller-applications", label: "ops.apps.title" },
  { key: "orders", icon: "box", to: "/orders", label: "o.orders" },
  { key: "returns", icon: "refund", to: "/returns", label: "ret.title" },
  { key: "cms", icon: "page", to: "/cms/pages", label: "gr.nav.cms" },
  { key: "payouts", icon: "bank", to: "/payouts", label: "pay.title" },
  { key: "fees", icon: "bank", to: "/fees", label: "fees.title" },
  { key: "finance", icon: "chart", to: "/finance", label: "fin.title" },
  { key: "funnel", icon: "filter", to: "/funnel", label: "an.title" },
  { key: "languages", icon: "doc", to: "/languages", label: "lang.title" },
  { key: "coupons", icon: "ticket", to: "/promo/coupons", label: "promo.admin.title" },
  { key: "users", icon: "users", to: "/users", label: "o.users" },
  { key: "adminAccounts", icon: "user", to: "/admins", label: "adminAccounts.title" },
  { key: "audit", icon: "doc", to: "/audit", label: "o.audit" },
  { key: "recon", icon: "swap", to: "/recon-breaks", label: "recon.title" },
  { key: "flags", icon: "flag", to: "/flags", label: "flags.nav" },
  { key: "deals", icon: "percent", to: "/deals", label: "dealAdmin.title" },
  { key: "reco", icon: "filter", to: "/reco", label: "recoAdmin.title" },
  { key: "support", icon: "chat", to: "/support", label: "support.queue.title" },
  { key: "fraud", icon: "warn", to: "/fraud", label: "fraud.title" },
  { key: "opsBrief", icon: "mail", to: "/ops/brief", label: "ops.brief" },
  { key: "trust", icon: "shield", to: "/trust", label: "trust.title" },
  { key: "takedowns", icon: "ban", to: "/trust/takedowns", label: "trust.takedowns.title" },
  { key: "media", icon: "image", to: "/media/moderation", label: "media.title" },
  { key: "userLookup", icon: "search", to: "/user-lookup", label: "lookup.title" },
  { key: "communitySeed", icon: "doc", to: "/community/seed", label: "seed.title" },
  { key: "notices", icon: "mail", to: "/notices", label: "notice.title" },
  { key: "chatEscalations", icon: "alert", to: "/chat/escalations", label: "chatDeadline.navLabel" },
  { key: "settings", icon: "settings", to: "/settings", label: "o.settings" },
  { key: "health", icon: "health", to: "/health", label: "health.title" },
] as const satisfies readonly { key: ScreenKey; to: string; label: string; icon: IconName }[];

/** Nav items the role may open; hidden items are also blocked by Gate. */
export const visibleNav = (role: Role) => NAV.filter((n) => atLeast(role, SCREEN_MIN_ROLE[n.key]));

export function Shell({ me }: { me: Me }) {
  const qc = useQueryClient();
  // Keyed on path so every route change replays the fade/slide entrance.
  const pathname = useRouterState({ select: (s) => s.location.pathname });
  const signOut = async () => {
    await api.logout().catch(() => undefined);
    qc.clear();
    await qc.invalidateQueries({ queryKey: ["me"] });
  };
  return (
    <div className="console-canvas min-h-dvh md:flex">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:start-2 focus:top-2 focus:z-50 glass p-2">
        {t("cn.skip")}
      </a>
      <aside className="m-3 flex flex-col gap-3 rounded-2xl bg-console-side p-3 text-console-side-text  md:sticky md:top-3 md:h-[calc(100dvh-1.5rem)] md:w-60 md:shrink-0">
        <div className="flex items-center gap-2.5 border-b border-hairline px-2 pb-3 pt-1">
          <span aria-hidden="true" className="grid size-8 place-items-center rounded-xl bg-console-side-active text-sm font-bold text-white">K</span>
          <span className="text-base font-semibold tracking-tight text-console-side-text">KOVIL</span>
          <AdminChip />
          {__DEMO__ ? <Badge label="Demo" tone="saffron" /> : null}
        </div>
        {__DEMO__ ? <DemoRoleSwitch current={me.role} /> : null}
        <nav aria-label={t("cn.nav")} className="-mx-1 flex gap-1 overflow-x-auto px-1 md:mx-0 md:flex-1 md:flex-col md:overflow-y-auto md:px-0">
          {visibleNav(me.role).map((n) => (
            <Link key={n.key} to={n.to} className="flex min-h-11 shrink-0 items-center gap-2.5 rounded-xl px-3 text-sm transition-colors hover:bg-console-side-hover"
              activeProps={{ className: "bg-console-side-active font-semibold text-ink" }} activeOptions={{ exact: n.to === "/" }}>
              <Icon name={n.icon} className="shrink-0" />
              {t(n.label)}
            </Link>
          ))}
        </nav>
        <div className="flex items-center justify-between gap-2 border-t border-hairline pt-3">
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-console-side-text">{me.displayName}</p>
            <p className="text-xs">{t(`roles.${me.role}`)}</p>
            <p className="text-[11px] text-console-side-muted">{t("legal.copyright")}</p>
          </div>
          <Button variant="ghost" className="min-h-9 px-3 text-sm" onClick={() => void signOut()}>{t("cn.signOut")}</Button>
        </div>
      </aside>
      <main id="main" className="min-w-0 flex-1 px-4 pb-10 pt-2 md:px-10 md:py-8">
        <div className="mx-auto max-w-7xl">
          <div key={pathname} className="route-enter stagger">
            <Outlet />
          </div>
        </div>
      </main>
    </div>
  );
}
