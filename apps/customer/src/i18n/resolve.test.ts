import { describe, expect, it } from "vitest";
import { initialLocale, isRtl, layoutDirection, pickLocale, translate, type Dict } from "./resolve";

const dicts: Partial<Record<"en" | "ko" | "ja", Dict>> = {
  en: { "shop.count": "{count} items", "shop.only_en": "English" },
  ko: { "shop.count": "{count}개", "shop.only_ko": "한국어" },
  ja: { "shop.count": "{count}点" },
};

describe("translate", () => {
  it("replaces both {arg} and {{arg}} placeholders", () => {
    expect(translate({ en: { k: "{{count}} left, {n} more" } }, "en", "k", { count: 2, n: 5 })).toBe("2 left, 5 more");
  });

  it("uses the requested locale and replaces args", () => {
    expect(translate(dicts, "ja", "shop.count", { count: 3 })).toBe("3点");
  });

  it("falls back to en, then ko, then the key", () => {
    expect(translate(dicts, "ja", "shop.only_en")).toBe("English");
    expect(translate(dicts, "ja", "shop.only_ko")).toBe("한국어");
    expect(translate(dicts, "ja", "missing.key")).toBe("missing.key");
  });
});

describe("initialLocale", () => {
  it("defaults to en on first visit and for unknown stored tags", () => {
    expect(initialLocale(null)).toBe("en");
    expect(initialLocale(undefined)).toBe("en");
    expect(initialLocale("xx")).toBe("en");
  });

  it("restores a stored supported locale", () => {
    expect(initialLocale("ko")).toBe("ko");
    expect(initialLocale("zh-Hans")).toBe("zh-Hans");
  });
});

describe("pickLocale and isRtl", () => {
  it("matches device tags by region then base language", () => {
    expect(pickLocale(["ko-KR", "en-US"])).toBe("ko");
    expect(pickLocale(["zh-Hans-CN"])).toBe("en");
    expect(pickLocale(["zh-Hans"])).toBe("zh-Hans");
    expect(pickLocale(["fr-FR"])).toBe("en");
  });

  it("takes the first supported entry of the full device preference list", () => {
    expect(pickLocale(["fr-FR", "ne-NP", "en-US"])).toBe("ne");
  });

  it("flags Arabic and Urdu as RTL", () => {
    expect(isRtl("ar")).toBe(true);
    expect(isRtl("ur")).toBe(true);
    expect(isRtl("ko")).toBe(false);
  });
});

describe("layoutDirection", () => {
  it("lays seller mode (ko, en) out left to right even when the app locale is RTL", () => {
    expect(layoutDirection("ko")).toBe("ltr");
    expect(layoutDirection("en")).toBe("ltr");
    expect(layoutDirection("ar")).toBe("rtl");
    expect(layoutDirection("ur")).toBe("rtl");
  });
});
