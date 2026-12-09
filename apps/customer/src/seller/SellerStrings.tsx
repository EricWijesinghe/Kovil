import { useEffect, useState, type ReactNode } from "react";
import { flatten, useT } from "../i18n";
import type { Dict, Locale } from "../i18n/resolve";

type Loader = () => Promise<{ default: Record<string, unknown> }>;

/**
 * Seller-only fragments. They are not in the eager dictionary (customer home bundle budget), so the
 * seller layout loads them before its children render.
 */
const SELLER_FRAGMENTS: Record<"en" | "ko", Loader[]> = {
  en: [
    () => import("@kovil/i18n/locales/pending/seller-pc-shell.en.json"),
    () => import("@kovil/i18n/locales/pending/p2-seller-solution-integration.en.json"),
    () => import("@kovil/i18n/locales/pending/p2-growth-seller-coupons.en.json"),
    () => import("@kovil/i18n/locales/pending/p2-seller-mobile-chat-claims.en.json"),
    () => import("@kovil/i18n/locales/pending/s23-s25-seller-cancel-chat.en.json"),
  ],
  ko: [
    () => import("@kovil/i18n/locales/pending/seller-pc-shell.ko.json"),
    () => import("@kovil/i18n/locales/pending/p2-seller-solution-integration.ko.json"),
    () => import("@kovil/i18n/locales/pending/p2-growth-seller-coupons.ko.json"),
    () => import("@kovil/i18n/locales/pending/p2-seller-mobile-chat-claims.ko.json"),
    () => import("@kovil/i18n/locales/pending/s23-s25-seller-cancel-chat.ko.json"),
  ],
};

async function loadDict(loaders: Loader[]): Promise<Dict> {
  const modules = await Promise.all(loaders.map((load) => load()));
  return Object.assign({}, ...modules.map((m) => flatten(m.default)));
}

export async function loadSellerStrings(): Promise<Partial<Record<Locale, Dict>>> {
  const [en, ko] = await Promise.all([loadDict(SELLER_FRAGMENTS.en), loadDict(SELLER_FRAGMENTS.ko)]);
  return { en, ko };
}

/** Renders children once the seller strings are in the dictionary, so no raw keys flash. */
export function SellerStrings({ children }: { children: ReactNode }) {
  const { extend } = useT();
  const [ready, setReady] = useState(false);
  useEffect(() => {
    let live = true;
    void loadSellerStrings().then((dicts) => {
      extend(dicts);
      if (live) setReady(true);
    });
    return () => {
      live = false;
    };
  }, [extend]);
  return ready ? <>{children}</> : null;
}
