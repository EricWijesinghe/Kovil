import { Link, Outlet, useRouterState } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { Suspense, useState } from "react";
import { api } from "../api/instance";
import type { Me } from "../api/types";
import { usePendingChatCount } from "../chat/pendingChatCount";
import { LOCALE, setConsoleLocale, t } from "../i18n/useT";
import { AdminChip } from "./AdminChip";
import { KovilWordmark } from "./KovilWordmark";
import { Icon } from "./icons";
import { Loading } from "./primitives";
import { visibleNav, type NavItem } from "./navItems";
import { TopBarTools } from "./topBar";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";

const BADGE_ITEM = "cs";

const isActive = (pathname: string, to: string) => (to === "/" ? pathname === "/" : pathname === to || pathname.startsWith(`${to}/`));

/** Prototype .side>a: 14px, 10px padding, 18px icon; `em` is the pink count badge. */
function PrimaryLink({ item, badge }: { item: NavItem; badge: number | undefined }) {
  return (
    <Link to={item.to} className="flex min-h-10 shrink-0 items-center gap-2.5 rounded-lg p-2.5 text-sm transition-colors hover:bg-console-side-hover"
      activeProps={{ className: "bg-console-side-active font-bold text-white" }} activeOptions={{ exact: item.to === "/" }}>
      <Icon name={item.icon} size={18} className="shrink-0" />
      <span className="min-w-0 truncate">{t(item.label)}</span>
      {badge !== undefined && badge > 0 ? (
        <em aria-label={t("aNav.pending", { count: badge })} className="ms-auto rounded-full bg-brand px-[7px] text-[11px] font-extrabold not-italic text-white">
          {badge}
        </em>
      ) : null}
    </Link>
  );
}

/** Screens outside the prototype menu: smaller, muted, collapsed unless the current page is one of them. */
function ToolsGroup({ items, pathname }: { items: NavItem[]; pathname: string }) {
  const [open, setOpen] = useState(() => items.some((n) => isActive(pathname, n.to)));
  if (items.length === 0) return null;
  return (
    <div data-nav-group="tools" className="flex shrink-0 gap-0.5 md:mt-2 md:flex-col md:border-t md:border-console-side-line md:pt-2">
      <button type="button" aria-expanded={open} aria-controls="nav-tools" onClick={() => setOpen((v) => !v)}
        className="flex min-h-9 shrink-0 items-center gap-1.5 rounded-lg px-2.5 text-xs font-semibold text-console-side-muted hover:bg-console-side-hover">
        <span>{t("aNav.tools")}</span>
        <span aria-hidden="true" className={`transition-transform ${open ? "rotate-90" : ""}`}>›</span>
      </button>
      {open ? (
        <div id="nav-tools" className="flex gap-0.5 md:flex-col">
          {items.map((n) => (
            <Link key={n.id} to={n.to} className="flex min-h-8 shrink-0 items-center gap-2 rounded-lg px-2.5 py-1.5 text-[13px] text-console-side-muted transition-colors hover:bg-console-side-hover hover:text-console-side-text"
              activeProps={{ className: "bg-console-side-active font-semibold text-white" }}>
              <Icon name={n.icon} size={16} className="shrink-0" />
              <span className="min-w-0 truncate">{t(n.label)}</span>
            </Link>
          ))}
        </div>
      ) : null}
    </div>
  );
}

/** Prototype .top .bell: links to the dashboard; the pink dot shows only when chats or claims are waiting. */
function Bell({ pending }: { pending: number | undefined }) {
  return (
    <Link to="/" aria-label={t("aNav.notifications")} className="relative inline-flex text-ink">
      <Icon name="bell" size={20} />
      {pending !== undefined && pending > 0 ? <i className="absolute end-0 top-0 size-[7px] rounded-full bg-brand" /> : null}
    </Link>
  );
}

export function Shell({ me }: { me: Me }) {
  const qc = useQueryClient();
  // Keyed on path so every route change replays the fade/slide entrance.
  const pathname = useRouterState({ select: (s) => s.location.pathname });
  const [locale, setLocale] = useState(LOCALE);
  const pending = usePendingChatCount();
  const nav = visibleNav(me.role);
  const toggleLocale = () => {
    const next = locale === "ko" ? "en" : "ko";
    setConsoleLocale(next);
    setLocale(next);
  };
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
      <aside className="flex flex-col gap-3 bg-console-side px-2.5 py-[18px] text-console-side-text md:sticky md:top-0 md:h-dvh md:w-[220px] md:shrink-0">
        <div className="flex items-center gap-2 px-2 pb-[18px] pt-0">
          <KovilWordmark onDark />
          <AdminChip />
        </div>
        <nav aria-label={t("cn.nav")} className="-mx-1 flex gap-1 overflow-x-auto px-1 md:mx-0 md:flex-1 md:flex-col md:gap-0 md:overflow-y-auto md:px-0">
          <div data-nav-group="primary" className="flex gap-1 md:flex-col md:gap-0">
            {nav.primary.map((n) => <PrimaryLink key={n.id} item={n} badge={n.id === BADGE_ITEM ? pending : undefined} />)}
          </div>
          <ToolsGroup items={nav.tools} pathname={pathname} />
        </nav>
        <div data-testid="side-foot" className="mt-auto flex flex-col gap-2 border-t border-console-side-line p-2.5 text-xs text-[#dddddd]">
          <div className="min-w-0">
            <p className="truncate">{me.displayName} · {t(`roles.${me.role}`)}</p>
            {me.mfaEnrolled ? <p className="text-console-side-muted">{t("aNav.mfaDone")}</p> : null}
            <p className="mt-1 text-[11px] text-console-side-muted">{COPYRIGHT_NOTICE}</p>
          </div>
          <div className="flex items-center justify-between gap-2">
            <button type="button" aria-label={t("cn.switchLanguage")} onClick={toggleLocale}
              className="min-h-9 rounded-lg px-2 text-xs font-semibold text-console-side-muted hover:bg-console-side-hover">
              {locale === "ko" ? "English" : "한국어"}
            </button>
            <button type="button" onClick={() => void signOut()}
              className="min-h-9 rounded-lg px-3 text-sm font-medium text-console-side-text hover:bg-console-side-hover">{t("cn.signOut")}</button>
          </div>
        </div>
      </aside>
      <main id="main" className="min-w-0 flex-1 px-4 pb-10 pt-2 md:px-7 md:py-[22px]">
        <div className="mx-auto max-w-7xl">
          <TopBarTools.Provider value={<Bell pending={pending} />}>
            <div key={`${pathname}:${locale}`} className="route-enter stagger">
              <Suspense fallback={<Loading label={t("c.loading")} />}>
                <Outlet />
              </Suspense>
            </div>
          </TopBarTools.Provider>
        </div>
      </main>
    </div>
  );
}
