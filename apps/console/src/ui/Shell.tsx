import { Link, Outlet } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { atLeast, SCREEN_MIN_ROLE, type Role, type ScreenKey } from "../auth/policy";
import { api } from "../api/instance";
import type { Me } from "../api/types";
import { t } from "../i18n/useT";
import { Button } from "./primitives";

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
  { key: "funnel", to: "/funnel", label: "an.title" },
  { key: "coupons", to: "/promo/coupons", label: "promo.admin.title" },
  { key: "users", to: "/users", label: "o.users" },
  { key: "audit", to: "/audit", label: "o.audit" },
  { key: "recon", to: "/recon-breaks", label: "recon.title" },
  { key: "flags", to: "/flags", label: "flags.nav" },
  { key: "deals", to: "/deals", label: "dealAdmin.title" },
  { key: "support", to: "/support", label: "support.queue.title" },
  { key: "fraud", to: "/fraud", label: "fraud.title" },
  { key: "opsBrief", to: "/ops/brief", label: "ops.brief" },
  { key: "settings", to: "/settings", label: "o.settings" },
] as const satisfies readonly { key: ScreenKey; to: string; label: string }[];

/** Nav items the role may open; hidden items are also blocked by Gate. */
export const visibleNav = (role: Role) => NAV.filter((n) => atLeast(role, SCREEN_MIN_ROLE[n.key]));

export function Shell({ me }: { me: Me }) {
  const qc = useQueryClient();
  const signOut = async () => {
    await api.logout().catch(() => undefined);
    qc.clear();
    await qc.invalidateQueries({ queryKey: ["me"] });
  };
  return (
    <div className="aurora min-h-dvh md:flex">
      <a href="#main" className="sr-only focus:not-sr-only focus:absolute focus:start-2 focus:top-2 focus:z-50 glass p-2">
        {t("cn.skip")}
      </a>
      <aside className="glass m-3 flex flex-col gap-2 p-3 md:w-56 md:shrink-0">
        <nav aria-label={t("cn.nav")} className="flex flex-col gap-1">
          {visibleNav(me.role).map((n) => (
            <Link key={n.key} to={n.to} className="min-h-11 rounded-xl px-3 py-2 text-start text-white/90 hover:bg-white/10"
              activeProps={{ className: "bg-white/15 text-saffron" }} activeOptions={{ exact: n.to === "/" }}>
              {t(n.label)}
            </Link>
          ))}
        </nav>
        <div className="mt-auto flex items-center justify-between gap-2 pt-3 text-sm text-white/[0.74]">
          <span>{me.displayName} · {me.role}{__DEMO__ ? " · demo data" : ""}</span>
          <Button variant="ghost" onClick={() => void signOut()}>{t("cn.signOut")}</Button>
        </div>
      </aside>
      <main id="main" className="min-w-0 flex-1 p-4 md:p-8">
        <Outlet />
      </main>
    </div>
  );
}
