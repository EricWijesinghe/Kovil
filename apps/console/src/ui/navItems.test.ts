import { describe, expect, it } from "vitest";
import { translate } from "../i18n";
import { NAV, visibleNav } from "./navItems";

// Prototype a-* sidebar order (kovil-mvp-prototype js/core.js ANAV), mapped to console routes.
const PROTOTYPE_ORDER = [
  "dashboard",
  "review",
  "sellers",
  "fees",
  "coupons",
  "orders",
  "support",
  "returns",
  "payouts",
  "reviewReports",
  "users",
  "reco",
  "adminAccounts",
] as const;

describe("admin sidebar nav", () => {
  it("starts with the prototype a-* screens in prototype order", () => {
    expect(NAV.slice(0, PROTOTYPE_ORDER.length).map((n) => n.key)).toEqual(PROTOTYPE_ORDER);
  });

  it("lists each screen once", () => {
    const keys = NAV.map((n) => n.key);
    expect(new Set(keys).size).toBe(keys.length);
  });

  it("resolves every label in ko and en (no raw translation keys on screen)", () => {
    for (const item of NAV) {
      for (const locale of ["ko", "en"]) {
        expect(translate(locale, item.label), `${locale}:${item.label}`).not.toBe(item.label);
      }
    }
  });

  it("shows the developer section to DEVELOPER only, branding to ADMIN too", () => {
    const keys = (role: "ADMIN" | "DEVELOPER") => visibleNav(role).map((n) => n.key);
    expect(keys("DEVELOPER")).toEqual(expect.arrayContaining(["devIntegrations", "branding", "devAudit"]));
    expect(keys("ADMIN")).toContain("branding");
    expect(keys("ADMIN")).not.toContain("devIntegrations");
    expect(keys("ADMIN")).not.toContain("devAudit");
  });

  it("hides items the role may not open", () => {
    expect(visibleNav("STAFF").some((n) => n.key === "adminAccounts")).toBe(false);
    expect(visibleNav("ADMIN").some((n) => n.key === "adminAccounts")).toBe(true);
  });
});
