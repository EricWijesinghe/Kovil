import type { Locale } from "./resolve";

// en and ko are bundled in index.tsx; every other locale loads on demand as its own chunk.
export const LOADERS: Partial<Record<Locale, () => Promise<{ default: Record<string, unknown> }>>> = {
  ja: () => import("@kovil/i18n/locales/ja.json"),
  "zh-Hans": () => import("@kovil/i18n/locales/zh-Hans.json"),
  vi: () => import("@kovil/i18n/locales/vi.json"),
  th: () => import("@kovil/i18n/locales/th.json"),
  ru: () => import("@kovil/i18n/locales/ru.json"),
  ar: () => import("@kovil/i18n/locales/ar.json"),
  ur: () => import("@kovil/i18n/locales/ur.json"),
  ne: () => import("@kovil/i18n/locales/ne.json"),
  bn: () => import("@kovil/i18n/locales/bn.json"),
  si: () => import("@kovil/i18n/locales/si.json"),
  uz: () => import("@kovil/i18n/locales/uz.json"),
  hi: () => import("@kovil/i18n/locales/hi.json"),
  id: () => import("@kovil/i18n/locales/id.json"),
  tl: () => import("@kovil/i18n/locales/tl.json"),
  km: () => import("@kovil/i18n/locales/km.json"),
  my: () => import("@kovil/i18n/locales/my.json"),
  mn: () => import("@kovil/i18n/locales/mn.json"),
  kk: () => import("@kovil/i18n/locales/kk.json"),
  ky: () => import("@kovil/i18n/locales/ky.json"),
};
