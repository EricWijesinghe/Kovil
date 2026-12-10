import { CONSOLE_DEFAULT_LOCALE, LOCALES, directionFor, ensureLocale, format, initialLocale, resolveLocale, translate } from "./index";

describe("i18n", () => {
  it("merges console-only overlay keys without dropping shared ones", () => {
    expect(translate("en", "review.tabReported")).toBe("Reported products");
    expect(translate("ko", "fees.col.category")).toBe("카테고리");
    expect(translate("en", "fees.title")).toBe("Fees");
    expect(translate("en", "productDelete.open")).toBe("Delete");
  });

  it("uses en fallback for unknown locales and keeps regional ko-like tags", () => {
    expect(resolveLocale("xx")).toBe("en");
    expect(resolveLocale("ko-KR")).toBe("ko");
    expect(resolveLocale("zh-Hans")).toBe("zh-Hans");
  });

  it("defaults first visit to en and ignores unknown stored tags", () => {
    expect(initialLocale(null)).toBe("en");
    expect(initialLocale(undefined)).toBe("en");
    expect(initialLocale("xx")).toBe("en");
    expect(initialLocale("ko")).toBe("ko");
  });

  it("fills both {name} and {{name}} placeholders and leaves unknown ones visible", () => {
    expect(format("Used {{used}} / {{quota}}", { used: 3, quota: 5 })).toBe("Used 3 / 5");
    expect(format("Hi {name}", { name: "Ko" })).toBe("Hi Ko");
    expect(format("Missing {{nope}}", {})).toBe("Missing {{nope}}");
  });

  it("defaults the console to ko on first visit", () => {
    expect(CONSOLE_DEFAULT_LOCALE).toBe("ko");
    expect(initialLocale(null, CONSOLE_DEFAULT_LOCALE)).toBe("ko");
  });

  it("uses the given fallback for first visit when one is given", () => {
    expect(initialLocale(null, "ko")).toBe("ko");
    expect(initialLocale("en", "ko")).toBe("en");
  });

  it("renders the ADMIN chip label in ko and en", () => {
    expect(translate("ko", "cn.adminChip")).toBe("ADMIN");
    expect(translate("en", "cn.adminChip")).toBe("ADMIN");
  });

  it("exposes all 21 locales for the switcher", () => {
    expect(LOCALES).toHaveLength(21);
    expect(LOCALES).toContain("en");
    expect(LOCALES).toContain("ar");
  });

  it("marks Arabic and Urdu right-to-left", () => {
    expect(directionFor("ar")).toBe("rtl");
    expect(directionFor("ur")).toBe("rtl");
    expect(directionFor("ko")).toBe("ltr");
  });

  it("interpolates ICU-lite args and leaves unknown placeholders visible", () => {
    expect(format("{n} items, {x}", { n: 3 })).toBe("3 items, {x}");
  });

  it("resolves flat dotted keys (en/ko) and nested keys (other locales)", async () => {
    expect(translate("en", "dash.ordersToday")).toBe("Orders today");
    expect(translate("ko", "dash.ordersToday")).toBe("오늘 주문");
    await ensureLocale("ar");
    expect(translate("ar", "dash.ordersToday")).toBe("طلبات اليوم");
  });

  it("returns the key itself when no dictionary defines it", () => {
    expect(translate("en", "cn.does.not.exist")).toBe("cn.does.not.exist");
  });

  it("resolves keys that live in pending locale files (P0-1: no raw keys on screen)", () => {
    expect(translate("en", "lang.title")).not.toBe("lang.title");
    expect(translate("en", "fin.title")).not.toBe("fin.title");
    expect(translate("ko", "fees.title")).not.toBe("fees.title");
    expect(translate("en", "cn.adminChip")).not.toBe("cn.adminChip");
    expect(translate("ko", "st.PROPOSED")).not.toBe("st.PROPOSED");
  });
});
