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
import couponsEn from "@kovil/i18n/locales/pending/p2-growth-coupons.en.json";
import couponsKo from "@kovil/i18n/locales/pending/p2-growth-coupons.ko.json";
import searchEn from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.en.json";
import searchKo from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.ko.json";
import pointsModelEn from "@kovil/i18n/locales/pending/c3-points-model-mismatch.en.json";
import pointsModelKo from "@kovil/i18n/locales/pending/c3-points-model-mismatch.ko.json";
import chatUiEn from "@kovil/i18n/locales/pending/chat-ui-translated.en.json";
import chatUiKo from "@kovil/i18n/locales/pending/chat-ui-translated.ko.json";
import buyerChatEn from "@kovil/i18n/locales/pending/c32-buyer-chat.en.json";
import buyerChatKo from "@kovil/i18n/locales/pending/c32-buyer-chat.ko.json";
import languageFirstEn from "@kovil/i18n/locales/pending/i18n-english-default-locales.en.json";
import languageFirstKo from "@kovil/i18n/locales/pending/i18n-english-default-locales.ko.json";
import addrNotifySettingsEn from "@kovil/i18n/locales/pending/c70-72-addresses-notify-settings.en.json";
import addrNotifySettingsKo from "@kovil/i18n/locales/pending/c70-72-addresses-notify-settings.ko.json";

import authEn from "@kovil/i18n/locales/pending/fx1.en.json";
import authKo from "@kovil/i18n/locales/pending/fx1.ko.json";
import quizEn from "@kovil/i18n/locales/pending/onboarding.en.json";
import quizKo from "@kovil/i18n/locales/pending/onboarding.ko.json";
import signupEn from "@kovil/i18n/locales/pending/c1-signup-terms-verify.en.json";
import optionsShareChatEn from "@kovil/i18n/locales/pending/c29-31-options-share-chat.en.json";
import optionsShareChatKo from "@kovil/i18n/locales/pending/c29-31-options-share-chat.ko.json";
import signupKo from "@kovil/i18n/locales/pending/c1-signup-terms-verify.ko.json";

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Record<string, unknown>[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([
    en,
    pendingEn,
    couponsEn,
    searchEn,
    quizEn,
    signupEn,
    authEn,
    sellerShellEn,
    sellerCouponsEn,
    sellerIntegrationEn,
    pointsModelEn,
    chatUiEn,
    buyerChatEn,
    optionsShareChatEn,
    languageFirstEn,
    addrNotifySettingsEn,
  ]),
  ko: flattenAll([
    ko,
    pendingKo,
    couponsKo,
    searchKo,
    quizKo,
    signupKo,
    authKo,
    sellerShellKo,
    sellerCouponsKo,
    sellerIntegrationKo,
    pointsModelKo,
    chatUiKo,
    buyerChatKo,
    optionsShareChatKo,
    languageFirstKo,
    addrNotifySettingsKo,
  ]),
};
type Module = { default: Record<string, unknown> };
/** Merges several locale modules into one deferred dictionary. */
const merged = (files: Promise<Module>[]): Promise<Module> =>
  Promise.all(files).then((ms) => ({ default: Object.assign({}, ...ms.map((m) => m.default)) }));
// Cart, coupon, address and order cancel/refund/claim strings load after mount, not in the eager dictionary (web bundle budget).
const DEFERRED: Record<"en" | "ko", () => Promise<Module>> = {
  en: () => merged([
    import("@kovil/i18n/locales/pending/c35-c36-c38-cart-address-coupon.en.json"),
    import("@kovil/i18n/locales/pending/c2-orders-t2-soldout-refund.en.json"),
    import("@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.en.json"),
    import("@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.en.json"),
    import("@kovil/i18n/locales/pending/c2-order-claim-entry-gate.en.json"),
  ]),
  ko: () => merged([
    import("@kovil/i18n/locales/pending/c35-c36-c38-cart-address-coupon.ko.json"),
    import("@kovil/i18n/locales/pending/c2-orders-t2-soldout-refund.ko.json"),
    import("@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.ko.json"),
    import("@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.ko.json"),
    import("@kovil/i18n/locales/pending/c2-order-claim-entry-gate.ko.json"),
  ]),
};
// Other locales load on demand; each dynamic import becomes its own chunk.
export const LOADERS: Partial<Record<Locale, () => Promise<{ default: Record<string, unknown> }>>> = {
  ja: () => import("@kovil/i18n/locales/ja.json"),
  "zh-Hans": () => import("@kovil/i18n/locales/zh-Hans.json"),
  vi: () => import("@kovil/i18n/locales/vi.json"),
  th: () => import("@kovil/i18n/locales/th.json"),
  ru: () => import("@kovil/i18n/locales/ru.json"),
  ar: () => import("@kovil/i18n/locales/ar.json"),
  ur: () => import("@kovil/i18n/locales/ur.json"),
  ne: () => import("@kovil/i18n/locales/ne.json"),
  bn: () => import("@kovil/i18n/locales/bn.json"),
  si: () => import("@kovil/i18n/locales/si.json"),
  uz: () => import("@kovil/i18n/locales/uz.json"),
  hi: () => import("@kovil/i18n/locales/hi.json"),
  id: () => import("@kovil/i18n/locales/id.json"),
  tl: () => import("@kovil/i18n/locales/tl.json"),
  km: () => import("@kovil/i18n/locales/km.json"),
  my: () => import("@kovil/i18n/locales/my.json"),
  mn: () => import("@kovil/i18n/locales/mn.json"),
  kk: () => import("@kovil/i18n/locales/kk.json"),
  ky: () => import("@kovil/i18n/locales/ky.json"),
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

type Ctx = {
  locale: Locale;
  setLocale: (l: Locale) => void;
  t: (key: string, args?: Record<string, string | number>) => string;
  /** Merges locale fragments (en and ko) into the dictionaries; lazily loaded routes use it. */
  addMessages: (en: Record<string, unknown>[], ko: Record<string, unknown>[]) => void;
};
const I18nCtx = createContext<Ctx | null>(null);

/** Ordered device preferences (navigator.languages first), so the first supported entry wins. */
function deviceLocales(): string[] {
  const prefs = typeof navigator !== "undefined" && Array.isArray(navigator.languages) ? [...navigator.languages] : [];
  return [...prefs, Intl.DateTimeFormat().resolvedOptions().locale];
}

export function I18nProvider({ children, initial }: { children: ReactNode; initial?: Locale }) {
  const [locale, setLocaleState] = useState<Locale>(
    initial ?? readStoredLocale() ?? pickLocale(deviceLocales()),
  );
  const [dicts, setDicts] = useState<Partial<Record<Locale, Dict>>>(BUILTIN);

  useEffect(() => {
    let live = true;
    void Promise.all([DEFERRED.en(), DEFERRED.ko()]).then(([en, ko]) => {
      if (live)
        setDicts((d) => ({
          ...d,
          en: { ...d.en, ...flatten(en.default) },
          ko: { ...d.ko, ...flatten(ko.default) },
        }));
    });
    return () => {
      live = false;
    };
  }, []);

  useEffect(() => {
    const loader = LOADERS[locale];
    if (!loader || dicts[locale]) return;
    let live = true;
    void loader().then((m) => {
      if (live) setDicts((d) => ({ ...d, [locale]: flatten(m.default) }));
    });
    return () => {
      live = false;
    };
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
  const addMessages = useCallback(
    (en: Record<string, unknown>[], ko: Record<string, unknown>[]) =>
      setDicts((d) => ({ ...d, en: { ...d.en, ...flattenAll(en) }, ko: { ...d.ko, ...flattenAll(ko) } })),
    [],
  );
  const value = useMemo<Ctx>(
    () => ({ locale, setLocale, t: (key, args) => translate(dicts, locale, key, args), addMessages }),
    [locale, dicts, setLocale, addMessages],
  );
  return <I18nCtx.Provider value={value}>{children}</I18nCtx.Provider>;
}

export function useT(): Ctx {
  const ctx = useContext(I18nCtx);
  if (!ctx) throw new Error("useT must be used inside I18nProvider");
  return ctx;
}
