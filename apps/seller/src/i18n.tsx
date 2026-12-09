import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
// Reuses the console's ICU-lite translator and locale dictionaries (packages/i18n/locales).
import { translate } from "../../console/src/i18n";

export type SellerLocale = "ko" | "en";

export const SELLER_LOCALE_KEY = "kovil.seller.locale.v1";

/** Korean is the seller center default; the stored choice wins, anything else falls back to ko. */
export function initialSellerLocale(stored: string | null | undefined): SellerLocale {
  return stored === "en" ? "en" : "ko";
}

interface LocaleValue {
  readonly locale: SellerLocale;
  readonly setLocale: (next: SellerLocale) => void;
  readonly t: (key: string, args?: Record<string, string | number>) => string;
}

const LocaleContext = createContext<LocaleValue | null>(null);

const readStored = (): string | null => (typeof localStorage === "undefined" ? null : localStorage.getItem(SELLER_LOCALE_KEY));

export function LocaleProvider({ children }: { readonly children: ReactNode }) {
  const [locale, setLocaleState] = useState<SellerLocale>(() => initialSellerLocale(readStored()));

  const setLocale = useCallback((next: SellerLocale) => {
    localStorage.setItem(SELLER_LOCALE_KEY, next);
    document.documentElement.lang = next;
    setLocaleState(next);
  }, []);

  const value = useMemo<LocaleValue>(
    () => ({
      locale,
      setLocale,
      t: (key, args) => translate(locale, `sellerCenter.${key}`, args),
    }),
    [locale, setLocale],
  );

  return <LocaleContext.Provider value={value}>{children}</LocaleContext.Provider>;
}

export function useT(): LocaleValue {
  const value = useContext(LocaleContext);
  if (value === null) throw new Error("useT must be used inside LocaleProvider");
  return value;
}
