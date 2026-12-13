import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { I18nManager, Platform, View } from "react-native";
import en from "@kovil/i18n/locales/en.json";
import { isRtl, layoutDirection, pickLocale, translate, type Dict, type Locale } from "./resolve";
import { readStoredLocale, writeStoredLocale } from "./localeChoice";

import wired0En from "@kovil/i18n/locales/pending/c1-browse-pdp-04-product-translation.en.json";
import wired1En from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.en.json";
import wired2En from "@kovil/i18n/locales/pending/c2-order-claim-entry-gate.en.json";
import wired3En from "@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.en.json";
import wired4En from "@kovil/i18n/locales/pending/c2-checkout-resume-assembly.en.json";
import wired5En from "@kovil/i18n/locales/pending/c1-checkout-overseas-card-first.en.json";
import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import cancelRefundEn from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.en.json";
import sellerShellEn from "@kovil/i18n/locales/pending/seller-pc-shell.en.json";
import sellerBarcodeEn from "@kovil/i18n/locales/pending/p2-seller-mobile-barcode-soldout-quickreg.en.json";
import couponsEn from "@kovil/i18n/locales/pending/p2-growth-coupons.en.json";
import categoryEn from "@kovil/i18n/locales/pending/c1-browse-pdp-03-category-sort-filter.en.json";
import searchEn from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.en.json";
import pointsModelEn from "@kovil/i18n/locales/pending/c3-points-model-mismatch.en.json";
import chatUiEn from "@kovil/i18n/locales/pending/chat-ui-translated.en.json";
import buyerChatEn from "@kovil/i18n/locales/pending/c32-buyer-chat.en.json";
import languageFirstEn from "@kovil/i18n/locales/pending/i18n-english-default-locales.en.json";
import addrNotifySettingsEn from "@kovil/i18n/locales/pending/c70-72-addresses-notify-settings.en.json";

import authEn from "@kovil/i18n/locales/pending/fx1.en.json";
import quizEn from "@kovil/i18n/locales/pending/onboarding.en.json";
import homeFeedEn from "@kovil/i18n/locales/pending/c1-browse-pdp-01-home-feed.en.json";
import signupEn from "@kovil/i18n/locales/pending/c1-signup-terms-verify.en.json";
import optionsShareChatEn from "@kovil/i18n/locales/pending/c29-31-options-share-chat.en.json";
import signupConsentEn from "@kovil/i18n/locales/pending/c1-signup-consent-resume.en.json";
import loginGateEn from "@kovil/i18n/locales/pending/cust-hw-login-gate.en.json";
import cancelRequestEn from "@kovil/i18n/locales/pending/c2-cancel-request-flow.en.json";
import notifyKindEn from "@kovil/i18n/locales/pending/c71-notify-kind-groups.en.json";

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Record<string, unknown>[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

export const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([
    en,
    categoryEn,
    homeFeedEn,
    pendingEn,
    cancelRefundEn,
    couponsEn,
    searchEn,
    quizEn,
    signupEn,
    signupConsentEn,
    loginGateEn,
    authEn,
    sellerShellEn,
    pointsModelEn,
    chatUiEn,
    buyerChatEn,
    optionsShareChatEn,
    languageFirstEn,
    addrNotifySettingsEn,
    wired0En,
    wired1En,
    wired2En,
    wired3En,
    wired4En,
    wired5En,
    sellerBarcodeEn,
    cancelRequestEn,
    notifyKindEn,
  ]),
};
// Cart, coupon, address, checkout-payment and seller-only strings load after mount, not in the eager dictionary (web bundle budget).
type LocaleModule = { default: Record<string, unknown> };
const DEFERRED: Record<"en", (() => Promise<LocaleModule>)[]> = {
  en: [
    () => import("@kovil/i18n/locales/pending/c35-c36-c38-cart-address-coupon.en.json"),
    () => import("@kovil/i18n/locales/pending/c39-41-checkout-payment.en.json"),
    () => import("@kovil/i18n/locales/pending/c-orders-points-coupons.en.json"),
    () => import("@kovil/i18n/locales/pending/p2-growth-seller-coupons.en.json"),
    () => import("@kovil/i18n/locales/pending/p2-seller-solution-integration.en.json"),
    () => import("@kovil/i18n/locales/pending/seller-sales-notices.en.json"),
    () => import("@kovil/i18n/locales/pending/seller-store.en.json"),
    () => import("@kovil/i18n/locales/pending/p2-seller-coupons.en.json"),
    () => import("@kovil/i18n/locales/pending/seller-dashboard-sales-kpi.en.json"),
    () => import("@kovil/i18n/locales/pending/settlement-statements.en.json"),
    () => import("@kovil/i18n/locales/pending/seller-return-pickup-copy.en.json"),
    () => import("@kovil/i18n/locales/pending/seller-states-motion-b.en.json"),
  ],
};
const loadDeferred = (locale: "en") =>
  Promise.all(DEFERRED[locale].map((load) => load())).then(
    (mods) => Object.assign({}, ...mods.map((m) => flatten(m.default))) as Dict,
  );
type Part = () => Promise<LocaleModule>;
/** One lazy chunk per locale: every file (main plus pending fragments) merged into one dictionary. */
const bundle = (parts: Part[]): Part => async () => ({
  default: Object.assign({}, ...(await Promise.all(parts.map((load) => load()))).map((m) => flatten(m.default))),
});
// Korean is not in the eager bundle (web bundle budget): one chunk with its main file and every pending fragment.
const KO_PARTS: Part[] = [
  () => import("@kovil/i18n/locales/ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-browse-pdp-03-category-sort-filter.ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-browse-pdp-01-home-feed.ko.json"),
  () => import("@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json"),
  () => import("@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.ko.json"),
  () => import("@kovil/i18n/locales/pending/p2-growth-coupons.ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-search-empty-and-typo.ko.json"),
  () => import("@kovil/i18n/locales/pending/onboarding.ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-signup-terms-verify.ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-signup-consent-resume.ko.json"),
  () => import("@kovil/i18n/locales/pending/cust-hw-login-gate.ko.json"),
  () => import("@kovil/i18n/locales/pending/fx1.ko.json"),
  () => import("@kovil/i18n/locales/pending/seller-pc-shell.ko.json"),
  () => import("@kovil/i18n/locales/pending/p2-seller-mobile-barcode-soldout-quickreg.ko.json"),
  () => import("@kovil/i18n/locales/pending/c3-points-model-mismatch.ko.json"),
  () => import("@kovil/i18n/locales/pending/chat-ui-translated.ko.json"),
  () => import("@kovil/i18n/locales/pending/c32-buyer-chat.ko.json"),
  () => import("@kovil/i18n/locales/pending/c29-31-options-share-chat.ko.json"),
  () => import("@kovil/i18n/locales/pending/i18n-english-default-locales.ko.json"),
  () => import("@kovil/i18n/locales/pending/c70-72-addresses-notify-settings.ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-browse-pdp-04-product-translation.ko.json"),
  () => import("@kovil/i18n/locales/pending/c2-order-claim-entry-gate.ko.json"),
  () => import("@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.ko.json"),
  () => import("@kovil/i18n/locales/pending/c2-checkout-resume-assembly.ko.json"),
  () => import("@kovil/i18n/locales/pending/c1-checkout-overseas-card-first.ko.json"),
  () => import("@kovil/i18n/locales/pending/c35-c36-c38-cart-address-coupon.ko.json"),
  () => import("@kovil/i18n/locales/pending/c39-41-checkout-payment.ko.json"),
  () => import("@kovil/i18n/locales/pending/c-orders-points-coupons.ko.json"),
  () => import("@kovil/i18n/locales/pending/p2-growth-seller-coupons.ko.json"),
  () => import("@kovil/i18n/locales/pending/p2-seller-solution-integration.ko.json"),
  () => import("@kovil/i18n/locales/pending/seller-sales-notices.ko.json"),
  () => import("@kovil/i18n/locales/pending/seller-store.ko.json"),
  () => import("@kovil/i18n/locales/pending/c2-cancel-request-flow.ko.json"),
  () => import("@kovil/i18n/locales/pending/c71-notify-kind-groups.ko.json"),
  () => import("@kovil/i18n/locales/pending/p2-seller-coupons.ko.json"),
  () => import("@kovil/i18n/locales/pending/seller-dashboard-sales-kpi.ko.json"),
  () => import("@kovil/i18n/locales/pending/settlement-statements.ko.json"),
  () => import("@kovil/i18n/locales/pending/seller-return-pickup-copy.ko.json"),
  () => import("@kovil/i18n/locales/pending/seller-states-motion-b.ko.json"),
];

// Other locales load on demand; each dynamic import becomes its own chunk.
export const LOADERS: Partial<Record<Locale, Part>> = {
  ko: bundle(KO_PARTS),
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

function setDocumentDir(locale: Locale): void {
  if (typeof document !== "undefined") document.documentElement.dir = isRtl(locale) ? "rtl" : "ltr";
}

/**
 * Provider internals a nested I18nScope needs: the shared dictionaries, a way to load another locale, and which
 * locales have settled (loaded, or failed and falling back to English) so the scope never flashes raw keys.
 */
type Internals = { dicts: Partial<Record<Locale, Dict>>; ensure: (l: Locale) => void; settled: ReadonlySet<Locale> };
const InternalsCtx = createContext<Internals | null>(null);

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
    void loadDeferred("en").then((en) => {
      if (live) setDicts((d) => ({ ...d, en: { ...d.en, ...en } }));
    });
    return () => {
      live = false;
    };
  }, []);

  // Tracks requested loads, not loaded dicts: addMessages can create a locale entry before its chunk arrives.
  const requested = useRef(new Set<Locale>());
  const [settled, setSettled] = useState<ReadonlySet<Locale>>(() => new Set(Object.keys(BUILTIN) as Locale[]));
  const settle = useCallback((l: Locale) => setSettled((prev) => (prev.has(l) ? prev : new Set([...prev, l]))), []);
  const ensure = useCallback((l: Locale) => {
    const loader = LOADERS[l];
    if (!loader) return settle(l);
    if (requested.current.has(l)) return;
    requested.current.add(l);
    loader()
      .then((m) => setDicts((d) => ({ ...d, [l]: { ...flatten(m.default), ...d[l] } })))
      // A failed chunk is retried on the next ensure; meanwhile the text falls back to English.
      .catch(() => requested.current.delete(l))
      .finally(() => settle(l));
  }, [settle]);
  useEffect(() => ensure(locale), [ensure, locale]);

  useEffect(() => {
    const rtl = isRtl(locale);
    if (Platform.OS === "web") {
      setDocumentDir(locale);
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
  const internals = useMemo<Internals>(() => ({ dicts, ensure, settled }), [dicts, ensure, settled]);
  return (
    <InternalsCtx.Provider value={internals}>
      <I18nCtx.Provider value={value}>{children}</I18nCtx.Provider>
    </InternalsCtx.Provider>
  );
}

/**
 * Overrides the display locale for a subtree (seller mode is Korean by default while the customer app keeps
 * its own choice). The scope owns its locale and setter; dictionaries and addMessages stay shared.
 */
export function I18nScope({ locale, setLocale, children }: { locale: Locale; setLocale: (l: Locale) => void; children: ReactNode }) {
  const parent = useT();
  const internals = useContext(InternalsCtx);
  if (!internals) throw new Error("I18nScope must be used inside I18nProvider");
  const { dicts, ensure, settled } = internals;
  useEffect(() => ensure(locale), [ensure, locale]);
  // Web text direction follows the scope (seller mode is ko/en) and returns to the app's locale on exit.
  // Native keeps the app-wide RTL flag (changing it needs a reload, ADR-029); the scope's root View sets the
  // Yoga direction instead, so an Arabic or Urdu customer entering Korean seller mode gets LTR without a reload.
  useEffect(() => {
    if (Platform.OS !== "web") return;
    setDocumentDir(locale);
    return () => setDocumentDir(parent.locale);
  }, [locale, parent.locale]);
  const value = useMemo<Ctx>(
    () => ({ locale, setLocale, t: (key, args) => translate(dicts, locale, key, args), addMessages: parent.addMessages }),
    [locale, setLocale, dicts, parent.addMessages],
  );
  if (!settled.has(locale)) return null;
  if (Platform.OS === "web") return <I18nCtx.Provider value={value}>{children}</I18nCtx.Provider>;
  return (
    <I18nCtx.Provider value={value}>
      <View style={{ flex: 1, direction: layoutDirection(locale) }}>{children}</View>
    </I18nCtx.Provider>
  );
}

export function useT(): Ctx {
  const ctx = useContext(I18nCtx);
  if (!ctx) throw new Error("useT must be used inside I18nProvider");
  return ctx;
}
