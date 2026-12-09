import { Link, Outlet, useRouterState } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import type { Me } from "../api/types";
import { LOCALE, setConsoleLocale, t } from "../i18n/useT";
import { DemoRoleSwitch } from "../demo/RoleSwitch";
import { AdminChip } from "./AdminChip";
import { KovilWordmark } from "./KovilWordmark";
import { Icon } from "./icons";
import { visibleNav } from "./navItems";

export function Shell({ me }: { me: Me }) {
  const qc = useQueryClient();
  // Keyed on path so every route change replays the fade/slide entrance.
  const pathname = useRouterState({ select: (s) => s.location.pathname });
  const [locale, setLocale] = useState(LOCALE);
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
      <aside className="m-3 flex flex-col gap-3 rounded-2xl bg-console-side p-3 text-console-side-text md:sticky md:top-3 md:h-[calc(100dvh-1.5rem)] md:w-60 md:shrink-0">
        <div className="flex items-center gap-2.5 border-b border-console-side-line px-2 pb-3 pt-1">
          <KovilWordmark />
          <AdminChip />
          {__DEMO__ ? <span className="inline-flex rounded-full bg-white/15 px-2.5 py-0.5 text-xs font-medium text-console-side-text">Demo</span> : null}
        </div>
        {__DEMO__ ? <DemoRoleSwitch current={me.role} /> : null}
        <nav aria-label={t("cn.nav")} className="-mx-1 flex gap-1 overflow-x-auto px-1 md:mx-0 md:flex-1 md:flex-col md:overflow-y-auto md:px-0">
          {visibleNav(me.role).map((n) => (
            <Link key={n.key} to={n.to} className="flex min-h-11 shrink-0 items-center gap-2.5 rounded-xl px-3 text-sm transition-colors hover:bg-console-side-hover"
              activeProps={{ className: "bg-console-side-active font-bold text-console-side-text" }} activeOptions={{ exact: n.to === "/" }}>
              <Icon name={n.icon} className="shrink-0" />
              {t(n.label)}
            </Link>
          ))}
        </nav>
        <div className="flex flex-col gap-2 border-t border-console-side-line pt-3">
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-console-side-text">{me.displayName}</p>
            <p className="text-xs text-console-side-muted">{t(`roles.${me.role}`)}</p>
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
      <main id="main" className="min-w-0 flex-1 px-4 pb-10 pt-2 md:px-10 md:py-8">
        <div className="mx-auto max-w-7xl">
          <div key={`${pathname}:${locale}`} className="route-enter stagger">
            <Outlet />
          </div>
        </div>
      </main>
    </div>
  );
}
