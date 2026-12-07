import { directionFor, resolveLocale, translate } from ".";

export const LOCALE = resolveLocale(typeof navigator === "undefined" ? "en" : navigator.language);

/** Translate with the console locale (ADR-029: fallback to en). */
export const t = (key: string, args?: Record<string, string | number>): string => translate(LOCALE, key, args);

export const applyDocumentLocale = (): void => {
  document.documentElement.lang = LOCALE;
  document.documentElement.dir = directionFor(LOCALE);
};
