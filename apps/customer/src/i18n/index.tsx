import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { I18nManager, Platform } from "react-native";
import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import { isRtl, pickLocale, translate, type Dict, type Locale } from "./resolve";
import { readStoredLocale, writeStoredLocale } from "./localeChoice";

import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import pendingKo from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json";
import sellerShellEn from "@kovil/i18n/locales/pending/seller-pc-shell.en.json";
import sellerShellKo from "@kovil/i18n/locales/pending/seller-pc-shell.ko.json";
import sellerCouponsEn from "@kovil/i18n/locales/pending/p2-growth-seller-coupons.en.json";
import sellerCouponsKo from "@kovil/i18n/locales/pending/p2-growth-seller-coupons.ko.json";
import sellerIntegrationEn from "@kovil/i18n/locales/pending/p2-seller-solution-integration.en.json";
import sellerIntegrationKo from "@kovil/i18n/locales/pending/p2-seller-solution-integration.ko.json";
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
import pointsModelEn from "@kovil/i18n/locales/pending/c3-points-model-mismatch.en.json";
import pointsModelKo from "@kovil/i18n/locales/pending/c3-points-model-mismatch.ko.json";
import chatUiEn from "@kovil/i18n/locales/pending/chat-ui-translated.en.json";
import chatUiKo from "@kovil/i18n/locales/pending/chat-ui-translated.ko.json";
import buyerChatEn from "@kovil/i18n/locales/pending/c32-buyer-chat.en.json";
import buyerChatKo from "@kovil/i18n/locales/pending/c32-buyer-chat.ko.json";

import authEn from "@kovil/i18n/locales/pending/fx1.en.json";
import authKo from "@kovil/i18n/locales/pending/fx1.ko.json";
import quizEn from "@kovil/i18n/locales/pending/onboarding.en.json";
import quizKo from "@kovil/i18n/locales/pending/onboarding.ko.json";
import homeFeedEn from "@kovil/i18n/locales/pending/c1-browse-pdp-01-home-feed.en.json";
import homeFeedKo from "@kovil/i18n/locales/pending/c1-browse-pdp-01-home-feed.ko.json";
import signupEn from "@kovil/i18n/locales/pending/c1-signup-terms-verify.en.json";
import signupKo from "@kovil/i18n/locales/pending/c1-signup-terms-verify.ko.json";

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Record<string, unknown>[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([en, pendingEn, categoryEn, couponsEn, wishlistEn, searchEn, browseSearchEn, homeFeedEn, quizEn, signupEn, authEn, sellerShellEn, sellerCouponsEn, sellerIntegrationEn, pointsModelEn, chatUiEn, buyerChatEn]),
  ko: flattenAll([ko, pendingKo, categoryKo, couponsKo, wishlistKo, searchKo, browseSearchKo, homeFeedKo, quizKo, signupKo, authKo, sellerShellKo, sellerCouponsKo, sellerIntegrationKo, pointsModelKo, chatUiKo, buyerChatKo]),
};
type Loader = () => Promise<{ default: Record<string, unknown> }>;
/** Main locale file merged with the shared search and filter copy for that locale. */
const withPending = (main: Loader, pending: Loader): Loader => async () => ({
  default: flattenAll([(await main()).default, (await pending()).default]),
});
// Other locales load on demand; each dynamic import becomes its own chunk. Keys missing in a locale fall back to en.
const LOADERS: Partial<Record<Locale, Loader>> = {
  ja: withPending(() => import("@kovil/i18n/locales/ja.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.ja.json")),
  "zh-Hans": withPending(() => import("@kovil/i18n/locales/zh-Hans.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.zh-Hans.json")),
  vi: withPending(() => import("@kovil/i18n/locales/vi.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.vi.json")),
  th: withPending(() => import("@kovil/i18n/locales/th.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.th.json")),
  ru: withPending(() => import("@kovil/i18n/locales/ru.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.ru.json")),
  ar: withPending(() => import("@kovil/i18n/locales/ar.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.ar.json")),
  ur: withPending(() => import("@kovil/i18n/locales/ur.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.ur.json")),
  ne: withPending(() => import("@kovil/i18n/locales/ne.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.ne.json")),
  bn: withPending(() => import("@kovil/i18n/locales/bn.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.bn.json")),
  si: withPending(() => import("@kovil/i18n/locales/si.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.si.json")),
  uz: withPending(() => import("@kovil/i18n/locales/uz.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.uz.json")),
  hi: withPending(() => import("@kovil/i18n/locales/hi.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.hi.json")),
  id: withPending(() => import("@kovil/i18n/locales/id.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.id.json")),
  tl: withPending(() => import("@kovil/i18n/locales/tl.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.tl.json")),
  km: withPending(() => import("@kovil/i18n/locales/km.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.km.json")),
  my: withPending(() => import("@kovil/i18n/locales/my.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.my.json")),
  mn: withPending(() => import("@kovil/i18n/locales/mn.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.mn.json")),
  kk: withPending(() => import("@kovil/i18n/locales/kk.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.kk.json")),
  ky: withPending(() => import("@kovil/i18n/locales/ky.json"), () => import("@kovil/i18n/locales/pending/c17-19-search-filter-copy.ky.json")),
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

function deviceLocales(): string[] {
  const list = Intl.DateTimeFormat().resolvedOptions().locale;
  return [list];
}

export function I18nProvider({ children, initial }: { children: ReactNode; initial?: Locale }) {
  const [locale, setLocaleState] = useState<Locale>(initial ?? readStoredLocale() ?? pickLocale(deviceLocales()));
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
    writeStoredLocale(l);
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
