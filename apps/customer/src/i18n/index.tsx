import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { I18nManager, Platform } from "react-native";
import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import { readStoredLocale, storeLocale } from "@kovil/i18n/src/locale.mjs";
import { defaultLocale, isRtl, translate, type Dict, type Locale } from "./resolve";

import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import pendingKo from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json";
import categoryEn from "@kovil/i18n/locales/pending/c1-browse-pdp-03-category-sort-filter.en.json";
import categoryKo from "@kovil/i18n/locales/pending/c1-browse-pdp-03-category-sort-filter.ko.json";
import couponsEn from "@kovil/i18n/locales/pending/p2-growth-coupons.en.json";
import couponsKo from "@kovil/i18n/locales/pending/p2-growth-coupons.ko.json";
import wishlistEn from "@kovil/i18n/locales/pending/c1-browse-pdp-06-wishlist-cosmetics.en.json";
import wishlistKo from "@kovil/i18n/locales/pending/c1-browse-pdp-06-wishlist-cosmetics.ko.json";
import browseSearchEn from "@kovil/i18n/locales/pending/c1-browse-pdp-02-search.en.json";
import browseSearchKo from "@kovil/i18n/locales/pending/c1-browse-pdp-02-search.ko.json";
import searchEn from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.en.json";
import searchKo from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.ko.json";
import authEn from "@kovil/i18n/locales/pending/fx1.en.json";
import authKo from "@kovil/i18n/locales/pending/fx1.ko.json";
import quizEn from "@kovil/i18n/locales/pending/onboarding.en.json";
import quizKo from "@kovil/i18n/locales/pending/onboarding.ko.json";
import signupEn from "@kovil/i18n/locales/pending/c1-signup-terms-verify.en.json";
import signupKo from "@kovil/i18n/locales/pending/c1-signup-terms-verify.ko.json";

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Record<string, unknown>[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([en, pendingEn, categoryEn, couponsEn, wishlistEn, searchEn, browseSearchEn, quizEn, signupEn, authEn]),
  ko: flattenAll([ko, pendingKo, categoryKo, couponsKo, wishlistKo, searchKo, browseSearchKo, quizKo, signupKo, authKo]),
};
// Other locales load on demand; each dynamic import becomes its own chunk.
const LOADERS: Partial<Record<Locale, () => Promise<{ default: Record<string, unknown> }>>> = {
  ar: () => import("@kovil/i18n/locales/ar.json"),
  bn: () => import("@kovil/i18n/locales/bn.json"),
  hi: () => import("@kovil/i18n/locales/hi.json"),
  id: () => import("@kovil/i18n/locales/id.json"),
  ja: () => import("@kovil/i18n/locales/ja.json"),
  kk: () => import("@kovil/i18n/locales/kk.json"),
  km: () => import("@kovil/i18n/locales/km.json"),
  ky: () => import("@kovil/i18n/locales/ky.json"),
  mn: () => import("@kovil/i18n/locales/mn.json"),
  my: () => import("@kovil/i18n/locales/my.json"),
  ne: () => import("@kovil/i18n/locales/ne.json"),
  ru: () => import("@kovil/i18n/locales/ru.json"),
  si: () => import("@kovil/i18n/locales/si.json"),
  th: () => import("@kovil/i18n/locales/th.json"),
  tl: () => import("@kovil/i18n/locales/tl.json"),
  ur: () => import("@kovil/i18n/locales/ur.json"),
  uz: () => import("@kovil/i18n/locales/uz.json"),
  vi: () => import("@kovil/i18n/locales/vi.json"),
  "zh-Hans": () => import("@kovil/i18n/locales/zh-Hans.json"),
};

export function flatten(obj: Record<string, unknown>, prefix = ""): Dict {
  const out: Dict = {};
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k;
    if (typeof v === "object" && v !== null) Object.assign(out, flatten(v as Record<string, unknown>, key));
    else out[key] = String(v);
  }
  return out;
}

type Ctx = { locale: Locale; setLocale: (l: Locale) => void; t: (key: string, args?: Record<string, string | number>) => string };
const I18nCtx = createContext<Ctx | null>(null);

export function I18nProvider({ children, initial }: { children: ReactNode; initial?: Locale }) {
  const [locale, setLocaleState] = useState<Locale>(initial ?? defaultLocale(readStoredLocale()));
  const [dicts, setDicts] = useState<Partial<Record<Locale, Dict>>>(BUILTIN);

  useEffect(() => {
    const loader = LOADERS[locale];
    if (!loader || dicts[locale]) return;
    let live = true;
    void loader().then((m) => { if (live) setDicts((d) => ({ ...d, [locale]: flatten(m.default) })); });
    return () => { live = false; };
  }, [locale, dicts]);

  useEffect(() => {
    const rtl = isRtl(locale);
    if (Platform.OS === "web") {
      if (typeof document !== "undefined") document.documentElement.dir = rtl ? "rtl" : "ltr";
    } else if (I18nManager.isRTL !== rtl) {
      // Native RTL switch takes effect after an app reload (ADR-029); the flag is stored for the next launch.
      I18nManager.allowRTL(rtl);
      I18nManager.forceRTL(rtl);
    }
  }, [locale]);

  const setLocale = useCallback((l: Locale) => {
    storeLocale(l);
    setLocaleState(l);
  }, []);
  const value = useMemo<Ctx>(
    () => ({ locale, setLocale, t: (key, args) => translate(dicts, locale, key, args) }),
    [locale, dicts, setLocale],
  );
  return <I18nCtx.Provider value={value}>{children}</I18nCtx.Provider>;
}

export function useT(): Ctx {
  const ctx = useContext(I18nCtx);
  if (!ctx) throw new Error("useT must be used inside I18nProvider");
  return ctx;
}
