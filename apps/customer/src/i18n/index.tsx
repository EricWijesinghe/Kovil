import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { I18nManager, Platform } from "react-native";
import { isRtl, pickLocale, translate, type Dict, type Locale } from "./resolve";
import { readStoredLocale, writeStoredLocale } from "./localeChoice";
import { BUILTIN, flatten, loadRouteDict, type RouteDict } from "./builtin";

export { flatten };

// Other locales load on demand; each dynamic import becomes its own chunk.
// shortcut: 14 of 21 locales have no loader yet and fall back to en, add a line here when each is translated.
const LOADERS: Partial<Record<Locale, () => Promise<{ default: Record<string, unknown> }>>> = {
  ja: () => import("@kovil/i18n/locales/ja.json"),
  "zh-Hans": () => import("@kovil/i18n/locales/zh-Hans.json"),
  vi: () => import("@kovil/i18n/locales/vi.json"),
  th: () => import("@kovil/i18n/locales/th.json"),
  ru: () => import("@kovil/i18n/locales/ru.json"),
  ar: () => import("@kovil/i18n/locales/ar.json"),
  ur: () => import("@kovil/i18n/locales/ur.json"),
};

type Ctx = {
  locale: Locale;
  setLocale: (l: Locale) => void;
  t: (key: string, args?: Record<string, string | number>) => string;
  addRouteDict: (locale: Locale, dict: Dict) => void;
};
const I18nCtx = createContext<Ctx | null>(null);

function deviceLocales(): string[] {
  const list = Intl.DateTimeFormat().resolvedOptions().locale;
  return [list];
}

export function I18nProvider({ children, initial }: { children: ReactNode; initial?: Locale }) {
  const [locale, setLocaleState] = useState<Locale>(initial ?? readStoredLocale() ?? pickLocale(deviceLocales()));
  const [dicts, setDicts] = useState<Partial<Record<Locale, Dict>>>(BUILTIN);
  const [routeDicts, setRouteDicts] = useState<Partial<Record<Locale, Dict>>>({});
  const addRouteDict = useCallback((l: Locale, d: Dict) => setRouteDicts((prev) => ({ ...prev, [l]: { ...prev[l], ...d } })), []);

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
  const value = useMemo<Ctx>(() => {
    const merged = withRouteDicts(dicts, routeDicts);
    return { locale, setLocale, addRouteDict, t: (key, args) => translate(merged, locale, key, args) };
  }, [locale, dicts, routeDicts, setLocale, addRouteDict]);
  return <I18nCtx.Provider value={value}>{children}</I18nCtx.Provider>;
}

/** Route keys override the shared dictionary for their locale. */
function withRouteDicts(base: Partial<Record<Locale, Dict>>, routes: Partial<Record<Locale, Dict>>): Partial<Record<Locale, Dict>> {
  const out = { ...base };
  for (const l of Object.keys(routes) as Locale[]) out[l] = { ...base[l], ...routes[l] };
  return out;
}

/** Loads a screen's pending keys for the current locale. Screens render keys as they arrive, so call it at the top of the route. */
export function useRouteDict(route: RouteDict) {
  const { locale, addRouteDict } = useT();
  useEffect(() => {
    let live = true;
    void loadRouteDict(route, locale).then((d) => { if (live) addRouteDict(locale, d); });
    return () => { live = false; };
  }, [route, locale, addRouteDict]);
}

export function useT(): Ctx {
  const ctx = useContext(I18nCtx);
  if (!ctx) throw new Error("useT must be used inside I18nProvider");
  return ctx;
}
