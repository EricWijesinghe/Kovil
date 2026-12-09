import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import type { Dict, Locale } from "./resolve";

import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import pendingKo from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json";
import categoryEn from "@kovil/i18n/locales/pending/c1-browse-pdp-03-category-sort-filter.en.json";
import categoryKo from "@kovil/i18n/locales/pending/c1-browse-pdp-03-category-sort-filter.ko.json";
import couponsEn from "@kovil/i18n/locales/pending/p2-growth-coupons.en.json";
import couponsKo from "@kovil/i18n/locales/pending/p2-growth-coupons.ko.json";
import wishlistEn from "@kovil/i18n/locales/pending/c1-browse-pdp-06-wishlist-cosmetics.en.json";
import wishlistKo from "@kovil/i18n/locales/pending/c1-browse-pdp-06-wishlist-cosmetics.ko.json";
import browseSearchEn from "@kovil/i18n/locales/pending/c1-browse-pdp-02-search.en.json";
import browseSearchKo from "@kovil/i18n/locales/pending/c1-browse-pdp-02-search.ko.json";
import searchEn from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.en.json";
import searchKo from "@kovil/i18n/locales/pending/c1-search-empty-and-typo.ko.json";
import pointsModelEn from "@kovil/i18n/locales/pending/c3-points-model-mismatch.en.json";
import pointsModelKo from "@kovil/i18n/locales/pending/c3-points-model-mismatch.ko.json";
import authEn from "@kovil/i18n/locales/pending/fx1.en.json";
import authKo from "@kovil/i18n/locales/pending/fx1.ko.json";
import quizEn from "@kovil/i18n/locales/pending/onboarding.en.json";
import quizKo from "@kovil/i18n/locales/pending/onboarding.ko.json";
import signupEn from "@kovil/i18n/locales/pending/c1-signup-terms-verify.en.json";
import signupKo from "@kovil/i18n/locales/pending/c1-signup-terms-verify.ko.json";
import checkoutC39En from "@kovil/i18n/locales/pending/c2-checkout-c39-c41.en.json";
import chatUiEn from "@kovil/i18n/locales/pending/chat-ui-translated.en.json";
import chatUiKo from "@kovil/i18n/locales/pending/chat-ui-translated.ko.json";
import buyerChatEn from "@kovil/i18n/locales/pending/c32-buyer-chat.en.json";
import buyerChatKo from "@kovil/i18n/locales/pending/c32-buyer-chat.ko.json";
import optionsShareChatEn from "@kovil/i18n/locales/pending/c29-31-options-share-chat.en.json";
import optionsShareChatKo from "@kovil/i18n/locales/pending/c29-31-options-share-chat.ko.json";
import checkoutC39Ko from "@kovil/i18n/locales/pending/c2-checkout-c39-c41.ko.json";

type Fragment = Record<string, unknown>;
/** Route-scoped fragments: loaded by their screen, not in the eager home dictionary (web bundle budget). */
export type RouteDict = "seller" | "checkout";

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Fragment[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

export function flatten(obj: Fragment, prefix = ""): Dict {
  const out: Dict = {};
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k;
    if (typeof v === "object" && v !== null) Object.assign(out, flatten(v as Fragment, key));
    else out[key] = String(v);
  }
  return out;
}

export const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([en, pendingEn, categoryEn, couponsEn, wishlistEn, searchEn, browseSearchEn, quizEn, signupEn, authEn, pointsModelEn, chatUiEn, buyerChatEn, optionsShareChatEn, checkoutC39En]),
  ko: flattenAll([ko, pendingKo, categoryKo, couponsKo, wishlistKo, searchKo, browseSearchKo, quizKo, signupKo, authKo, pointsModelKo, chatUiKo, buyerChatKo, optionsShareChatKo, checkoutC39Ko]),
};

type Loaded = { default: Fragment };

const SELLER_EN = () => Promise.all([
  import("@kovil/i18n/locales/pending/seller-pc-shell.en.json"),
  import("@kovil/i18n/locales/pending/p2-growth-seller-coupons.en.json"),
  import("@kovil/i18n/locales/pending/p2-seller-solution-integration.en.json"),
]);
const SELLER_KO = () => Promise.all([
  import("@kovil/i18n/locales/pending/seller-pc-shell.ko.json"),
  import("@kovil/i18n/locales/pending/p2-growth-seller-coupons.ko.json"),
  import("@kovil/i18n/locales/pending/p2-seller-solution-integration.ko.json"),
]);
const CHECKOUT_EN = () => Promise.all([
  import("@kovil/i18n/locales/pending/c1-checkout-overseas-card-first.en.json"),
  import("@kovil/i18n/locales/pending/c2-checkout-points-quote.en.json"),
  import("@kovil/i18n/locales/pending/c2-checkout-resume-assembly.en.json"),
  import("@kovil/i18n/locales/pending/p2-payments-easypay-methods.en.json"),
]);
const CHECKOUT_KO = () => Promise.all([
  import("@kovil/i18n/locales/pending/c1-checkout-overseas-card-first.ko.json"),
  import("@kovil/i18n/locales/pending/c2-checkout-points-quote.ko.json"),
  import("@kovil/i18n/locales/pending/c2-checkout-resume-assembly.ko.json"),
  import("@kovil/i18n/locales/pending/p2-payments-easypay-methods.ko.json"),
]);

const ROUTE_LOADERS: Record<RouteDict, Record<"en" | "ko", () => Promise<Loaded[]>>> = {
  seller: { en: SELLER_EN, ko: SELLER_KO },
  checkout: { en: CHECKOUT_EN, ko: CHECKOUT_KO },
};

/** Loads one route's keys for a locale. Other locales use the en keys, same as the eager dictionaries. */
export async function loadRouteDict(route: RouteDict, locale: Locale): Promise<Dict> {
  const loaders = ROUTE_LOADERS[route];
  const parts = await (locale === "ko" ? loaders.ko : loaders.en)();
  return flattenAll(parts.map((m) => m.default));
}
