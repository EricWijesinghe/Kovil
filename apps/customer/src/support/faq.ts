/**
 * Help center entries. shortcut: CMS kind FAQ is not in ContentValidator KINDS (BLOG, NEWS,
 * LANDING), so FAQ copy ships with the app; move to /v1/content/FAQ when the kind exists.
 */
export const FAQ_IDS = ["shipping", "returns", "payment", "account"] as const;
export type FaqId = (typeof FAQ_IDS)[number];
