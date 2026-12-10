import type { ReactNode } from "react";
import { Link, useNavigate } from "@tanstack/react-router";
import { useAuth } from "../auth";
import { useT, type SellerLocale } from "../i18n";
import { useDashboardSummary } from "../useDashboardSummary";
import { navBadgeCount, type NavBadgeKey } from "../todayRules";
import { Icon, type IconName } from "./Icon";
import { Logo } from "./Logo";

// Prototype SNAV order and icons (js/core.js). Items without a screen yet link to the placeholder route.
const NAV: readonly { readonly key: string; readonly to: string; readonly icon: IconName; readonly badge?: NavBadgeKey }[] = [
  { key: "today", to: "/", icon: "grid" },
  { key: "products", to: "/soon/products", icon: "tag" },
  { key: "orders", to: "/orders/paid", icon: "box", badge: "orders" },
  { key: "chat", to: "/chat", icon: "chat", badge: "chat" },
  { key: "settlement", to: "/sales", icon: "chart" },
  { key: "store", to: "/soon/store", icon: "store" },
  { key: "notices", to: "/soon/notices", icon: "mega" },
];

const LINK_BASE = "flex items-center gap-2.5 rounded-lg p-2.5 text-sm text-[#bbbbbb] hover:bg-white/[0.07] hover:text-white";
const LINK_ACTIVE = "bg-white/[0.12] font-bold text-white";

export function SellerShell({ children }: { readonly children: ReactNode }) {
  const { t, locale, setLocale } = useT();
  const { session, signOut } = useAuth();
  const navigate = useNavigate();
  const summary = useDashboardSummary();
  const nextLocale: SellerLocale = locale === "ko" ? "en" : "ko";

  const onSignOut = () => {
    signOut();
    void navigate({ to: "/login" });
  };

  return (
    <div className="grid min-h-screen grid-cols-[220px_1fr] bg-page text-ink">
      <aside className="flex flex-col bg-side px-2.5 py-[18px] text-[#bbbbbb]">
        <div className="flex items-center gap-2 px-2 pb-[18px]">
          <Logo onDark />
          <span className="rounded border border-[#555555] px-1.5 py-px text-[11px] font-bold text-[#dddddd]">Seller</span>
        </div>
        <nav className="flex flex-col gap-0.5" aria-label={t("brand.badge")}>
          {NAV.map((item) => {
            const badge = item.badge === undefined ? null : navBadgeCount(summary.data, item.badge);
            return (
              <Link key={item.key} to={item.to} className={LINK_BASE} activeProps={{ className: `${LINK_BASE} ${LINK_ACTIVE}` }}>
                <Icon name={item.icon} />
                <span>{t(`nav.${item.key}`)}</span>
                {badge !== null && <em className="ml-auto rounded-full bg-brand px-1.5 text-[11px] font-extrabold not-italic text-white">{badge}</em>}
              </Link>
            );
          })}
        </nav>
        <div className="mt-auto flex flex-col gap-1.5 border-t border-[#333333] p-2.5 text-xs text-[#dddddd]">
          <span className="truncate font-bold">{session?.me.name}</span>
          <div className="flex gap-3 text-[#888888]">
            <button type="button" className="underline" onClick={() => setLocale(nextLocale)}>
              {t("lang.toggle")}
            </button>
            <button type="button" className="underline" onClick={onSignOut}>
              {t("nav.signOut")}
            </button>
          </div>
        </div>
      </aside>
      <main className="flex min-w-0 flex-col bg-page">{children}</main>
    </div>
  );
}
