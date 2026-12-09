import type { ReactNode } from "react";
import { Link, useNavigate } from "@tanstack/react-router";
import { useAuth } from "../auth";
import { useT, type SellerLocale } from "../i18n";

// Prototype order (s-today ... s-warnings). Items without a screen yet link to the placeholder route.
const NAV: readonly { readonly key: string; readonly to: string }[] = [
  { key: "today", to: "/" },
  { key: "products", to: "/soon/products" },
  { key: "orders", to: "/soon/orders" },
  { key: "shipping", to: "/soon/shipping" },
  { key: "cancels", to: "/soon/cancels" },
  { key: "returns", to: "/soon/returns" },
  { key: "settlement", to: "/soon/settlement" },
  { key: "warnings", to: "/soon/warnings" },
  { key: "store", to: "/soon/store" },
  { key: "leave", to: "/soon/leave" },
];

const LINK_BASE = "block rounded-lg px-3 py-2.5 text-sm text-neutral-400 hover:bg-white/10 hover:text-white";

export function SellerShell({ children }: { readonly children: ReactNode }) {
  const { t, locale, setLocale } = useT();
  const { session, signOut } = useAuth();
  const navigate = useNavigate();
  const nextLocale: SellerLocale = locale === "ko" ? "en" : "ko";

  const onSignOut = () => {
    signOut();
    void navigate({ to: "/login" });
  };

  return (
    <div className="grid min-h-screen grid-cols-[220px_1fr] bg-white text-neutral-900">
      <aside className="flex flex-col bg-[#1F1F1F] px-3 py-5 text-neutral-400">
        <div className="px-3 pb-6">
          <div className="text-xl font-extrabold tracking-tight text-white">kovil</div>
          <div className="mt-1 inline-block rounded bg-white/15 px-1.5 py-0.5 text-[11px] font-bold text-white">{t("brand.badge")}</div>
        </div>
        <nav className="flex flex-col gap-0.5" aria-label={t("brand.badge")}>
          {NAV.map((item) => (
            <Link key={item.key} to={item.to} className={LINK_BASE} activeProps={{ className: `${LINK_BASE} bg-white/15 font-bold text-white` }}>
              {t(`nav.${item.key}`)}
            </Link>
          ))}
        </nav>
        <div className="mt-auto flex flex-col gap-2 px-3 pt-6 text-xs">
          <span className="truncate text-neutral-500">{session?.me.name}</span>
          <button type="button" className="text-left underline" onClick={() => setLocale(nextLocale)}>
            {t("lang.toggle")}
          </button>
          <button type="button" className="text-left underline" onClick={onSignOut}>
            {t("nav.signOut")}
          </button>
        </div>
      </aside>
      <main className="min-w-0 p-8">{children}</main>
    </div>
  );
}
