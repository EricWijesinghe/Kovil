import { LOCALE_STORAGE_KEY, directionFor, initialLocale, translate } from ".";

const storage = (): Storage | undefined => (typeof localStorage === "undefined" ? undefined : localStorage);

/** Console locale: the stored choice, else ko (planner decision for the admin console; English is one toggle away). Never navigator.language. */
export const CONSOLE_DEFAULT_LOCALE = "ko";
export let LOCALE = initialLocale(storage()?.getItem(LOCALE_STORAGE_KEY) ?? CONSOLE_DEFAULT_LOCALE);

/** Translate with the console locale (ADR-029: fallback to en). */
export const t = (key: string, args?: Record<string, string | number>): string => translate(LOCALE, key, args);

export const applyDocumentLocale = (): void => {
  document.documentElement.lang = LOCALE;
  document.documentElement.dir = directionFor(LOCALE);
};

export const setConsoleLocale = (locale: string): void => {
  LOCALE = initialLocale(locale);
  storage()?.setItem(LOCALE_STORAGE_KEY, LOCALE);
  applyDocumentLocale();
};
