import { Link, Outlet, useRouterState } from "@tanstack/react-router";
import { useQueryClient } from "@tanstack/react-query";
import { Suspense, useState } from "react";
import { api } from "../api/instance";
import type { Me } from "../api/types";
import { LOCALE, setConsoleLocale, t } from "../i18n/useT";
import { AdminChip } from "./AdminChip";
import { KovilWordmark } from "./KovilWordmark";
import { Icon } from "./icons";
import { Loading } from "./primitives";
import { visibleNav } from "./navItems";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";
import { useAppConfig } from "@kovil/config/app-config";

export function Shell({ me }: { me: Me }) {
  const qc = useQueryClient();
  const appConfig = useAppConfig();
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
      <aside className="flex flex-col gap-3 bg-console-side px-2.5 py-[18px] text-console-side-text md:sticky md:top-0 md:h-dvh md:w-[220px] md:shrink-0">
        <div className="flex items-center gap-2 px-2 pb-[18px] pt-0">
          {appConfig.logo.custom && appConfig.logo.url ? (
            <img src={appConfig.logo.url} alt={appConfig.appName} className="h-8 max-w-[120px] object-contain" />
          ) : (
            <KovilWordmark onDark />
          )}
          <AdminChip />
        </div>
        <nav aria-label={t("cn.nav")} className="-mx-1 flex gap-1 overflow-x-auto px-1 md:mx-0 md:flex-1 md:flex-col md:gap-0 md:overflow-y-auto md:px-0">
          {visibleNav(me.role).map((n) => (
            <Link key={n.key} to={n.to} className="flex min-h-10 shrink-0 items-center gap-2.5 rounded-lg px-2.5 py-2.5 text-sm transition-colors hover:bg-console-side-hover"
              activeProps={{ className: "bg-console-side-active font-bold text-white" }} activeOptions={{ exact: n.to === "/" }}>
              <Icon name={n.icon} className="shrink-0" />
              <span className="min-w-0 truncate">{t(n.label)}</span>
            </Link>
          ))}
        </nav>
        <div className="mt-auto flex flex-col gap-2 border-t border-console-side-line px-2.5 pt-2.5">
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-console-side-text">{me.displayName}</p>
            <p className="text-xs text-console-side-muted">{t(`roles.${me.role}`)}</p>
            <p className="text-[11px] text-console-side-muted">{COPYRIGHT_NOTICE}</p>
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
          <div key={`${pathname}:${locale}`} className="route-enter stagger">
            <Suspense fallback={<Loading label={t("c.loading")} />}>
              <Outlet />
            </Suspense>
          </div>
        </div>
      </main>
    </div>
  );
}
