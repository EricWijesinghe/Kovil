import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { setApiLocale } from "../services";
import type { MessageKey } from "./ko";
import { DEFAULT_LOCALE, translate, translateCode, type Locale, type Vars } from "./translate";

interface I18n {
  locale: Locale;
  setLocale: (next: Locale) => void;
  t: (key: MessageKey, vars?: Vars) => string;
  /** API status codes: `code("seller.status.", s)`. Unknown codes show as-is. */
  code: (prefix: string, value: string) => string;
}

const Ctx = createContext<I18n | null>(null);

/** Korean by default; English is a per-session switch in More (staff policy keeps Korean as the record language). */
export function I18nProvider({ children }: { children: ReactNode }) {
  const [locale, set] = useState<Locale>(DEFAULT_LOCALE);
  const setLocale = useCallback((next: Locale) => {
    setApiLocale(next);
    set(next);
  }, []);
  const value = useMemo<I18n>(
    () => ({
      locale,
      setLocale,
      t: (key, vars) => translate(locale, key, vars),
      code: (prefix, v) => translateCode(locale, prefix, v),
    }),
    [locale, setLocale],
  );
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useT(): I18n {
  const v = useContext(Ctx);
  if (!v) throw new Error("useT outside I18nProvider");
  return v;
}

export type { MessageKey };
