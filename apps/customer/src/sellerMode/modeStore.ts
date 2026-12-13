import type { Locale } from "../i18n/resolve";
import { backing } from "../i18n/localeChoice";

/**
 * Seller mode preferences, kept apart from the customer's choices: the customer app stays in its own language
 * (English by default) while seller mode is Korean by default (company plan: seller work is in Korean, with an
 * English switch). Pure parsers plus thin read/write helpers over the shared key-value backing.
 */

export const SELLER_LOCALE_KEY = "kovil.sellerLocale.v1";
export const APP_MODE_KEY = "kovil.appMode.v1";

/** Seller center languages (same pair as the PC seller center). */
export const SELLER_LOCALES = ["ko", "en"] as const satisfies readonly Locale[];
export type SellerLocale = (typeof SELLER_LOCALES)[number];
export const DEFAULT_SELLER_LOCALE: SellerLocale = "ko";

export type AppMode = "shop" | "seller";

export function parseSellerLocale(raw: string | null): SellerLocale {
  return SELLER_LOCALES.find((l) => l === raw) ?? DEFAULT_SELLER_LOCALE;
}

export function parseAppMode(raw: string | null): AppMode {
  return raw === "seller" ? "seller" : "shop";
}

/** The other seller language, for the one-tap switch in the seller header. */
export function otherSellerLocale(current: SellerLocale): SellerLocale {
  return current === "ko" ? "en" : "ko";
}

/** Reopen in seller mode only when seller mode was last used and the account still holds the SELLER role. */
export function startMode(stored: AppMode, isSeller: boolean): AppMode {
  return stored === "seller" && isSeller ? "seller" : "shop";
}

export const readSellerLocale = (): SellerLocale => parseSellerLocale(backing().getItem(SELLER_LOCALE_KEY));
export const writeSellerLocale = (locale: SellerLocale): void => backing().setItem(SELLER_LOCALE_KEY, locale);
export const readAppMode = (): AppMode => parseAppMode(backing().getItem(APP_MODE_KEY));
export const writeAppMode = (mode: AppMode): void => backing().setItem(APP_MODE_KEY, mode);
