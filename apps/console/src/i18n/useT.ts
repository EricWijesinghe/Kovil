import { readStoredLocale } from "../../../../packages/i18n/src/locale.mjs";
import { directionFor, resolveLocale, translate } from ".";

export const LOCALE = resolveLocale(readStoredLocale());

/** Translate with the console locale (ADR-063: en unless the user stored a choice). */
export const t = (key: string, args?: Record<string, string | number>): string => translate(LOCALE, key, args);

export const applyDocumentLocale = (): void => {
  document.documentElement.lang = LOCALE;
  document.documentElement.dir = directionFor(LOCALE);
};
