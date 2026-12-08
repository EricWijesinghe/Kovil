import { Link, Outlet, useRouterState } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { atLeast, SCREEN_MIN_ROLE, type Role, type ScreenKey } from "../auth/policy";
import { api } from "../api/instance";
import type { Me } from "../api/types";
import { t } from "../i18n/useT";
import { Badge, Button } from "./primitives";
import { DemoRoleSwitch } from "../demo/RoleSwitch";

const NAV = [
  { key: "dashboard", to: "/", label: "o.dashboard" },
  { key: "review", to: "/review", label: "o.reviewQueue" },
  { key: "reviewReports", to: "/review-reports", label: "ops.reports.title" },
  { key: "sellers", to: "/sellers", label: "o.sellers" },
  { key: "sellerApplications", to: "/seller-applications", label: "ops.apps.title" },
  { key: "orders", to: "/orders", label: "o.orders" },
  { key: "returns", to: "/returns", label: "ret.title" },
  { key: "ads", to: "/ads/campaigns", label: "gr.nav.ads" },
  { key: "cms", to: "/cms/pages", label: "gr.nav.cms" },
  { key: "payouts", to: "/payouts", label: "pay.title" },
  { key: "finance", to: "/finance", label: "fin.title" },
  { key: "funnel", to: "/funnel", label: "an.title" },
  { key: "coupons", to: "/promo/coupons", label: "promo.admin.title" },
  { key: "notices", to: "/notices", label: "notices.admin.title" },
  { key: "reco", to: "/recommendations", label: "reco.admin.title" },
  { key: "users", to: "/users", label: "o.users" },
  { key: "audit", to: "/audit", label: "o.audit" },
  { key: "recon", to: "/recon-breaks", label: "recon.title" },
  { key: "flags", to: "/flags", label: "flags.nav" },
  { key: "deals", to: "/deals", label: "dealAdmin.title" },
  { key: "support", to: "/support", label: "support.queue.title" },
  { key: "fraud", to: "/fraud", label: "fraud.title" },
  { key: "opsBrief", to: "/ops/brief", label: "ops.brief" },
  { key: "trust", to: "/trust", label: "trust.title" },
  { key: "takedowns", to: "/trust/takedowns", label: "trust.takedowns.title" },
  { key: "media", to: "/media/moderation", label: "media.title" },
  { key: "userLookup", to: "/user-lookup", label: "lookup.title" },
  { key: "chatEscalations", to: "/chat/escalations", label: "chatDeadline.navLabel" },
  { key: "settings", to: "/settings", label: "o.settings" },
  { key: "health", to: "/health", label: "health.title" },
] as const satisfies readonly { key: ScreenKey; to: string; label: string }[];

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
      <aside className="glass m-3 flex flex-col gap-3 p-3 md:sticky md:top-3 md:h-[calc(100dvh-1.5rem)] md:w-60 md:shrink-0">
        <div className="flex items-center gap-2.5 border-b border-hairline px-2 pb-3 pt-1">
          <span aria-hidden="true" className="grid size-8 place-items-center rounded-xl bg-action text-sm font-bold text-ink">K</span>
          <span className="text-base font-semibold tracking-tight">KOVIL</span>
          {__DEMO__ ? <Badge label="Demo" tone="saffron" /> : null}
        </div>
        {__DEMO__ ? <DemoRoleSwitch current={me.role} /> : null}
        <nav aria-label={t("cn.nav")} className="-mx-1 flex gap-1 overflow-x-auto px-1 md:mx-0 md:flex-1 md:flex-col md:overflow-y-auto md:px-0">
          {visibleNav(me.role).map((n) => (
            <Link key={n.key} to={n.to} className="flex min-h-11 shrink-0 items-center rounded-xl px-3 text-sm text-ink transition-colors hover:bg-black/[0.05]"
              activeProps={{ className: "bg-black/[0.08] font-semibold text-action-text" }} activeOptions={{ exact: n.to === "/" }}>
              {t(n.label)}
            </Link>
          ))}
        </nav>
        <div className="flex items-center justify-between gap-2 border-t border-hairline pt-3">
          <div className="min-w-0">
            <p className="truncate text-sm font-medium">{me.displayName}</p>
            <p className="text-xs text-dim">{t(`roles.${me.role}`)}</p>
            <p className="text-[11px] text-dim">{t("legal.copyright")}</p>
          </div>
          <Button variant="ghost" className="min-h-9 px-3 text-sm" onClick={() => void signOut()}>{t("cn.signOut")}</Button>
        </div>
      </aside>
      <main id="main" className="min-w-0 flex-1 px-4 pb-10 pt-2 md:px-10 md:py-8">
        <div className="mx-auto max-w-6xl">
          <div key={pathname} className="route-enter stagger">
            <Outlet />
          </div>
        </div>
      </main>
    </div>
  );
}
