import { directionFor, format, resolveLocale, translate } from "./index";

describe("i18n", () => {
  it("uses en fallback for unknown locales and keeps regional ko-like tags", () => {
    expect(resolveLocale("xx")).toBe("en");
    expect(resolveLocale("ko-KR")).toBe("ko");
    expect(resolveLocale("zh-Hans")).toBe("zh-Hans");
  });

  it("marks Arabic and Urdu right-to-left", () => {
    expect(directionFor("ar")).toBe("rtl");
    expect(directionFor("ur")).toBe("rtl");
    expect(directionFor("ko")).toBe("ltr");
  });

  it("interpolates ICU-lite args and leaves unknown placeholders visible", () => {
    expect(format("{n} items, {x}", { n: 3 })).toBe("3 items, {x}");
  });

  it("returns the key itself when no dictionary defines it", () => {
    expect(translate("en", "cn.does.not.exist")).toBe("cn.does.not.exist");
  });
});
