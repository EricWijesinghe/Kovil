"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";

type Tab = { key: "home" | "orders" | "chat" | "products" | "more"; path: string; live: boolean };

// Chat, Products and More belong to other tasks: shown for the shell, not yet navigable.
const TABS: readonly Tab[] = [
  { key: "home", path: "/seller", live: true },
  { key: "orders", path: "/seller/orders", live: true },
  { key: "chat", path: "/seller/chat", live: false },
  { key: "products", path: "/seller/products", live: false },
  { key: "more", path: "/seller/more", live: false },
];

export function SellerTabBar({ locale }: { locale: Locale }) {
  const pathname = usePathname();
  return (
    <nav className="k-seller-tabs" aria-label="Seller navigation">
      {TABS.map((tab) => {
        const href = `/${locale}${tab.path}`;
        const active = tab.live && (pathname === href || (tab.key === "home" && pathname === `${href}/`));
        const label = t(locale, `seller.tabs.${tab.key}`);
        if (!tab.live) {
          return (
            <span key={tab.key} className="k-seller-tab" aria-disabled="true">
              {label}
            </span>
          );
        }
        return (
          <Link key={tab.key} href={href} className="k-seller-tab" aria-current={active ? "page" : undefined}>
            {label}
          </Link>
        );
      })}
    </nav>
  );
}
