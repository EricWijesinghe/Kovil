import { describe, expect, it } from "vitest";
import { initialSellerLocale } from "./i18n";
import { translate } from "../../console/src/i18n";
import { INVOICE_REASON_CODES } from "./orderRules";

describe("seller locale", () => {
  it("defaults to Korean and keeps a stored English choice", () => {
    expect(initialSellerLocale(null)).toBe("ko");
    expect(initialSellerLocale("fr")).toBe("ko");
    expect(initialSellerLocale("en")).toBe("en");
  });

  it("has Korean and English copy for every seller key used by the shell", () => {
    for (const key of ["sellerCenter.nav.today", "sellerCenter.today.title", "sellerCenter.login.submit"]) {
      expect(translate("ko", key)).not.toBe(key);
      expect(translate("en", key)).not.toBe(key);
    }
  });

  it("has a Korean and English reason sentence for every invoice rejection code", () => {
    for (const code of [...INVOICE_REASON_CODES, "unknown"]) {
      const key = `sellerCenter.invoice.reason.${code}`;
      expect(translate("ko", key)).not.toBe(key);
      expect(translate("en", key)).not.toBe(key);
    }
  });

  it("has Korean and English copy for every invoice row status and the save banner", () => {
    const statuses = ["found", "notFound", "unavailable", "checking", "typing", "dueSoon", "overdue"];
    const banner = ["done", "failedTitle", "failedBody", "failedBodyNone"];
    const keys = [...statuses.map((s) => `status.${s}`), ...banner.map((b) => `banner.${b}`), "result.shipped", "colStatus"];
    for (const key of keys.map((k) => `sellerCenter.invoice.${k}`)) {
      expect(translate("ko", key)).not.toBe(key);
      expect(translate("en", key)).not.toBe(key);
    }
  });
});
