import { en } from "./en";
import { ko, type MessageKey } from "./ko";

export type Locale = "ko" | "en";
export const LOCALES: readonly Locale[] = ["ko", "en"];
export const DEFAULT_LOCALE: Locale = "ko";

const DICTS: Record<Locale, Record<MessageKey, string>> = { ko, en };

export type Vars = Record<string, string | number>;

/** `{name}` placeholders; a missing variable stays visible as `{name}` rather than printing "undefined". */
export const format = (template: string, vars?: Vars): string =>
  vars ? template.replace(/\{(\w+)\}/g, (m, k: string) => (k in vars ? String(vars[k]) : m)) : template;

export const translate = (locale: Locale, key: MessageKey, vars?: Vars): string =>
  format(DICTS[locale][key], vars);

/** Thousands separators without Intl (Hermes builds may lack full ICU). */
export const groupDigits = (n: number): string =>
  Math.trunc(n)
    .toString()
    .replace(/\B(?=(\d{3})+(?!\d))/g, ",");

/** Dynamic keys (status codes from the API) fall back to the raw code when the dictionary has no entry. */
export const translateCode = (locale: Locale, prefix: string, code: string): string => {
  const key = `${prefix}${code}`;
  return key in ko ? translate(locale, key as MessageKey) : code;
};
