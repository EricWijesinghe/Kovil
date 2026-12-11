import soldOutCancelEn from "@kovil/i18n/locales/pending/p2-seller-soldout-cancel-chat.en.json";
import soldOutCancelKo from "@kovil/i18n/locales/pending/p2-seller-soldout-cancel-chat.ko.json";
import { t } from "@/lib/messages";

type Tree = { [key: string]: string | Tree };

const flatten = (tree: Tree, prefix = ""): Record<string, string> =>
  Object.entries(tree).reduce<Record<string, string>>((acc, [key, value]) => {
    const path = `${prefix}${key}`;
    return typeof value === "string" ? { ...acc, [path]: value } : { ...acc, ...flatten(value, `${path}.`) };
  }, {});

// Sold-out / cancel-request copy is still a pending fragment; everything else lives in the main locale files.
const PENDING: Record<"en" | "ko", Record<string, string>> = {
  en: flatten(soldOutCancelEn as Tree),
  ko: flatten(soldOutCancelKo as Tree),
};

/** Seller mobile copy. English is the default; Korean is selectable (company rule). */
export function sellerT(locale: string, key: string, args: Record<string, string | number> = {}): string {
  const raw = (locale === "ko" ? PENDING.ko : PENDING.en)[key] ?? PENDING.en[key];
  if (raw === undefined) return t(locale === "ko" ? "ko" : "en", key, args);
  return raw.replace(/\{(\w+)\}/g, (match, name: string) => (name in args ? String(args[name]) : match));
}
