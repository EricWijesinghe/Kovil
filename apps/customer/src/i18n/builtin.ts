import en from "@kovil/i18n/locales/en.json";
import ko from "@kovil/i18n/locales/ko.json";
import type { Dict, Locale } from "./resolve";

import pendingEn from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.en.json";
import pendingKo from "@kovil/i18n/locales/pending/c2-orders-t1-receipt-email.ko.json";
import cancelEn from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.en.json";
import cancelKo from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.ko.json";
import claimEn from "@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.en.json";
import claimKo from "@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.ko.json";
import couponsEn from "@kovil/i18n/locales/pending/p2-growth-coupons.en.json";
import couponsKo from "@kovil/i18n/locales/pending/p2-growth-coupons.ko.json";

export function flatten(obj: Record<string, unknown>, prefix = ""): Dict {
  const out: Dict = {};
  for (const [k, v] of Object.entries(obj)) {
    const key = prefix ? `${prefix}.${k}` : k;
    if (typeof v === "object" && v !== null) Object.assign(out, flatten(v as Record<string, unknown>, key));
    else out[key] = String(v);
  }
  return out;
}

/** Locale dicts bundled with the app. Pending c2 (orders) keys must be listed here or they render as raw keys. */
export const BUILTIN: Partial<Record<Locale, Dict>> = {
  en: flatten({ ...en, ...pendingEn, ...cancelEn, ...claimEn, ...couponsEn }),
  ko: flatten({ ...ko, ...pendingKo, ...cancelKo, ...claimKo, ...couponsKo }),
};
