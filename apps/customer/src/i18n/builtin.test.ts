import { describe, expect, it } from "vitest";
import cancelEn from "@kovil/i18n/locales/pending/c2-orders-t6-cancel-refund-e2e.en.json";
import claimEn from "@kovil/i18n/locales/pending/c2-orders-t5-claim-chat-help.en.json";
import { BUILTIN } from "./builtin";
import { translate } from "./resolve";

const c2Keys = [...Object.keys(cancelEn), ...Object.keys(claimEn)];

describe("BUILTIN c2 order dictionaries", () => {
  it.each(["en", "ko"] as const)("resolves every c2 cancel and claim key in %s", (locale) => {
    for (const key of c2Keys) {
      expect(BUILTIN[locale]?.[key], key).toBeDefined();
      expect(translate(BUILTIN, locale, key)).not.toBe(key);
    }
  });
});
