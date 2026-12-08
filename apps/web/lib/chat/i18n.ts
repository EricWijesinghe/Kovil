import en from "@kovil/i18n/locales/pending/chat-ui-translated.en.json";
import ko from "@kovil/i18n/locales/pending/chat-ui-translated.ko.json";

const DICTS: Readonly<Record<string, Readonly<Record<string, string>>>> = { en, ko };

/** Chat strings: Korean when selected, English source otherwise. */
export const chatT = (locale: string, key: keyof typeof en): string => DICTS[locale]?.[key] ?? en[key];
