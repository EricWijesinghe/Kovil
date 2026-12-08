import { describe, expect, it } from "vitest";
import { CONTENT_LOCALES, DEFAULT_LOCALE, LOCALES, isLocale, negotiateLocale, textDirection } from "./locales";

describe("locales", () => {
  it("bundles 21 locales including zh-Hans", () => {
    expect(LOCALES).toHaveLength(21);
    expect(isLocale("zh-Hans")).toBe(true);
    expect(isLocale("fr")).toBe(false);
  });

  it("marks only ar and ur as right-to-left", () => {
    expect(textDirection("ar")).toBe("rtl");
    expect(textDirection("ur")).toBe("rtl");
    expect(textDirection("ko")).toBe("ltr");
  });

  it("negotiates the first supported language from Accept-Language", () => {
    expect(negotiateLocale("fr-FR,en;q=0.8")).toBe("en");
    expect(negotiateLocale("ja-JP")).toBe("ja");
    expect(negotiateLocale("ko-KR,ko;q=0.9,en;q=0.8")).toBe("ko");
    expect(negotiateLocale("zh-TW,zh;q=0.9")).toBe("zh-Hans");
  });

  it("falls back to the default locale when nothing matches", () => {
    expect(DEFAULT_LOCALE).toBe("en");
    expect(negotiateLocale(null)).toBe(DEFAULT_LOCALE);
    expect(negotiateLocale("xx-YY")).toBe(DEFAULT_LOCALE);
  });

  it("publishes hreflang only for ko and en", () => {
    expect([...CONTENT_LOCALES].sort()).toEqual(["en", "ko"]);
  });
});
