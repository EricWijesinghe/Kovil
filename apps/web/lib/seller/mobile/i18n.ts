import en from "@kovil/i18n/locales/pending/p2-seller-mobile-shell-home-orders.en.json";
import ko from "@kovil/i18n/locales/pending/p2-seller-mobile-shell-home-orders.ko.json";
import soldOutCancelEn from "@kovil/i18n/locales/pending/p2-seller-soldout-cancel-chat.en.json";
import soldOutCancelKo from "@kovil/i18n/locales/pending/p2-seller-soldout-cancel-chat.ko.json";

type Tree = { [key: string]: string | Tree };

const flatten = (tree: Tree, prefix = ""): Record<string, string> =>
  Object.entries(tree).reduce<Record<string, string>>((acc, [key, value]) => {
    const path = `${prefix}${key}`;
    return typeof value === "string" ? { ...acc, [path]: value } : { ...acc, ...flatten(value, `${path}.`) };
  }, {});

const MESSAGES: Record<"en" | "ko", Record<string, string>> = {
  en: flatten({ ...(en as Tree), ...(soldOutCancelEn as Tree) }),
  ko: flatten({ ...(ko as Tree), ...(soldOutCancelKo as Tree) }),
};

/** Seller mobile copy. English is the default; Korean is selectable (company rule). */
export function sellerT(locale: string, key: string, args: Record<string, string | number> = {}): string {
  const table = locale === "ko" ? MESSAGES.ko : MESSAGES.en;
  const raw = table[key] ?? MESSAGES.en[key] ?? key;
  return raw.replace(/\{(\w+)\}/g, (match, name: string) => (name in args ? String(args[name]) : match));
}
