import { describe, expect, it } from "vitest";
import en from "../../../../packages/i18n/locales/en.json";
import ko from "../../../../packages/i18n/locales/ko.json";
import { ROLES } from "./policy";

// TG-U10: role badges (AdminAccounts, Users, Shell footer) render t(`roles.${role}`); a missing key shows raw.
describe("role labels", () => {
  for (const [locale, dict] of [["en", en], ["ko", ko]] as const) {
    it(`labels every console role in ${locale}`, () => {
      const roles = (dict as { roles?: Record<string, unknown> }).roles ?? {};
      for (const role of ROLES) {
        const label = roles[role];
        expect(typeof label === "string" && label.trim().length > 0, `${locale}:roles.${role}`).toBe(true);
      }
    });
  }

  it("names 재무 as Finance / 재무", () => {
    expect(en.roles.FINANCE).toBe("Finance");
    expect(ko.roles.FINANCE).toBe("재무");
  });
});
