import { useCallback, useEffect, useState, type ReactNode } from "react";
import { I18nScope, useT } from "../../i18n";
import type { Locale } from "../../i18n/resolve";
import {
  SELLER_LOCALES, readSellerLocale, writeAppMode, writeSellerLocale, type SellerLocale,
} from "../../sellerMode/modeStore";

const isSellerLocale = (l: Locale): l is SellerLocale => (SELLER_LOCALES as readonly Locale[]).includes(l);

/**
 * Seller mode around every /seller screen: Korean by default with its own stored language (the customer app's
 * language is untouched), remembers seller mode for the next launch, and loads the seller-mode strings with the
 * seller chunk so the customer bundle stays inside its budget.
 */
export function SellerModeScope({ children }: { readonly children: ReactNode }) {
  const { addMessages } = useT();
  const [locale, setLocaleState] = useState<SellerLocale>(readSellerLocale);
  const [ready, setReady] = useState(false);

  useEffect(() => writeAppMode("seller"), []);

  useEffect(() => {
    let live = true;
    void Promise.all([
      import("@kovil/i18n/locales/pending/seller-mode-switch.en.json"),
      import("@kovil/i18n/locales/pending/seller-mode-switch.ko.json"),
      // Dashboard sales chart strings: shipped as a pending batch but never loaded, so the title showed a raw key.
      import("@kovil/i18n/locales/pending/seller-dashboard-sales-kpi.en.json"),
      import("@kovil/i18n/locales/pending/seller-dashboard-sales-kpi.ko.json"),
    ])
      .then(([en, ko, salesEn, salesKo]) => {
        if (live) addMessages([en.default, salesEn.default], [ko.default, salesKo.default]);
      })
      // A failed chunk must not blank seller mode (and its way back to shopping): render with the fallback text.
      .catch(() => undefined)
      .finally(() => {
        if (live) setReady(true);
      });
    return () => {
      live = false;
    };
  }, [addMessages]);

  const setLocale = useCallback((next: Locale) => {
    if (!isSellerLocale(next)) return;
    writeSellerLocale(next);
    setLocaleState(next);
  }, []);

  if (!ready) return null;
  return (
    <I18nScope locale={locale} setLocale={setLocale}>
      {children}
    </I18nScope>
  );
}
