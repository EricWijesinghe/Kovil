import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import type { Dict, Locale } from "./resolve";
import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import pendingKo from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json";
import sellerShellEn from "@kovil/i18n/locales/pending/seller-pc-shell.en.json";
import sellerShellKo from "@kovil/i18n/locales/pending/seller-pc-shell.ko.json";
import sellerCouponsEn from "@kovil/i18n/locales/pending/p2-growth-seller-coupons.en.json";
import sellerCouponsKo from "@kovil/i18n/locales/pending/p2-growth-seller-coupons.ko.json";
import sellerIntegrationEn from "@kovil/i18n/locales/pending/p2-seller-solution-integration.en.json";
import sellerIntegrationKo from "@kovil/i18n/locales/pending/p2-seller-solution-integration.ko.json";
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
import checkoutC39Ko from "@kovil/i18n/locales/pending/c2-checkout-c39-c41.ko.json";
import overseasEn from "@kovil/i18n/locales/pending/c1-checkout-overseas-card-first.en.json";
import overseasKo from "@kovil/i18n/locales/pending/c1-checkout-overseas-card-first.ko.json";
import pointsQuoteEn from "@kovil/i18n/locales/pending/c2-checkout-points-quote.en.json";
import pointsQuoteKo from "@kovil/i18n/locales/pending/c2-checkout-points-quote.ko.json";
import resumeAssemblyEn from "@kovil/i18n/locales/pending/c2-checkout-resume-assembly.en.json";
import resumeAssemblyKo from "@kovil/i18n/locales/pending/c2-checkout-resume-assembly.ko.json";
import easyPayMethodsEn from "@kovil/i18n/locales/pending/p2-payments-easypay-methods.en.json";
import easyPayMethodsKo from "@kovil/i18n/locales/pending/p2-payments-easypay-methods.ko.json";

/** Deep-merges locale files so a pending file can add keys under a shared namespace (e.g. `auth`). */
function flattenAll(parts: Record<string, unknown>[]): Dict {
  return Object.assign({}, ...parts.map((p) => flatten(p)));
}

export const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flattenAll([en, pendingEn, categoryEn, couponsEn, wishlistEn, searchEn, browseSearchEn, quizEn, signupEn, authEn, sellerShellEn, sellerCouponsEn, sellerIntegrationEn, pointsModelEn, checkoutC39En, overseasEn, pointsQuoteEn, resumeAssemblyEn, easyPayMethodsEn]),
  ko: flattenAll([ko, pendingKo, categoryKo, couponsKo, wishlistKo, searchKo, browseSearchKo, quizKo, signupKo, authKo, sellerShellKo, sellerCouponsKo, sellerIntegrationKo, pointsModelKo, checkoutC39Ko, overseasKo, pointsQuoteKo, resumeAssemblyKo, easyPayMethodsKo]),
};

export function flatten(obj: Record<string, unknown>, prefix = ""): Dict {
  const out: Dict = {};
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k;
    if (typeof v === "object" && v !== null) Object.assign(out, flatten(v as Record<string, unknown>, key));
    else out[key] = String(v);
  }
  return out;
}

