import { useEffect, useState, type ReactNode } from "react";
import { flatten, useT } from "../i18n";
import type { Dict, Locale } from "../i18n/resolve";

/**
 * Seller-only strings (sold-out, cancel requests, translated chat) stay out of the eager dictionary:
 * they load with the seller layout, so the customer home bundle does not grow (web bundle budget).
 */
export async function loadSellerStrings(): Promise<Partial<Record<Locale, Dict>>> {
  const [chatEn, actionEn, chatKo, actionKo] = await Promise.all([
    import("@kovil/i18n/locales/pending/p2-seller-mobile-chat-claims.en.json"),
    import("@kovil/i18n/locales/pending/s23-s25-seller-cancel-chat.en.json"),
    import("@kovil/i18n/locales/pending/p2-seller-mobile-chat-claims.ko.json"),
    import("@kovil/i18n/locales/pending/s23-s25-seller-cancel-chat.ko.json"),
  ]);
  return {
    en: { ...flatten(chatEn.default), ...flatten(actionEn.default) },
    ko: { ...flatten(chatKo.default), ...flatten(actionKo.default) },
  };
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
