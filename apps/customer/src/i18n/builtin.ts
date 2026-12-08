import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import type { Dict, Locale } from "./resolve";

import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import pendingKo from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json";
import cancelEn from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.en.json";
import cancelKo from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.ko.json";
import claimEn from "@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.en.json";
import claimKo from "@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.ko.json";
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
import authEn from "@kovil/i18n/locales/pending/fx1.en.json";
import authKo from "@kovil/i18n/locales/pending/fx1.ko.json";
import quizEn from "@kovil/i18n/locales/pending/onboarding.en.json";
import quizKo from "@kovil/i18n/locales/pending/onboarding.ko.json";
import signupEn from "@kovil/i18n/locales/pending/c1-signup-terms-verify.en.json";
import signupKo from "@kovil/i18n/locales/pending/c1-signup-terms-verify.ko.json";

export function flatten(obj: Record<string, unknown>, prefix = ""): Dict {
  const out: Dict = {};
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k;
    if (typeof v === "object" && v !== null) Object.assign(out, flatten(v as Record<string, unknown>, key));
    else out[key] = String(v);
  }
  return out;
}

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Record<string, unknown>[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

/** Locale dicts bundled with the app. Pending keys must be listed here or they render as raw keys. */
export const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([en, pendingEn, cancelEn, claimEn, categoryEn, couponsEn, wishlistEn, searchEn, browseSearchEn, quizEn, signupEn, authEn]),
  ko: flattenAll([ko, pendingKo, cancelKo, claimKo, categoryKo, couponsKo, wishlistKo, searchKo, browseSearchKo, quizKo, signupKo, authKo]),
};
