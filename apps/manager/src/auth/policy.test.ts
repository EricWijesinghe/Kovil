import { describe, expect, it } from "vitest";
import * as consolePolicy from "../../../console/src/auth/policy";
import {
  atLeast,
  canStopCoupons,
  isManagerRole,
  primaryRole,
  ROLE_RANK,
  SECTION_KEYS,
  SECTION_MIN_ROLE,
  sectionAllowed,
} from "./policy";

describe("manager policy", () => {
  it("matches the console role ranks and staff roles", () => {
    expect(ROLE_RANK).toEqual(consolePolicy.ROLE_RANK);
    expect(
      ["STAFF", "FINANCE", "ADMIN", "DEVELOPER"].every((r) =>
        consolePolicy.isConsoleRole(r as consolePolicy.Role),
      ),
    ).toBe(true);
  });

  it("reuses the console minimum role for every section that exists there", () => {
    const consoleMin = consolePolicy.SCREEN_MIN_ROLE as Record<string, string>;
    for (const key of SECTION_KEYS) {
      if (key === "reports" || key === "notices") continue; // composites, checked below
      expect(consoleMin[key], key).toBe(SECTION_MIN_ROLE[key]);
    }
    expect(SECTION_MIN_ROLE.reports).toBe(consoleMin.reviewReports);
    expect(SECTION_MIN_ROLE.reports).toBe(consoleMin.trust);
    expect(SECTION_MIN_ROLE.reports).toBe(consoleMin.community);
  });

  it("never exposes a DEVELOPER-only section", () => {
    expect(Object.values(SECTION_MIN_ROLE)).not.toContain("DEVELOPER");
  });

  it("picks the highest known role and ignores unknown strings", () => {
    expect(primaryRole(["STAFF", "ADMIN"])).toBe("ADMIN");
    expect(primaryRole(["ROOT", "STAFF"])).toBe("STAFF");
    expect(primaryRole([])).toBe("CUSTOMER");
  });

  it("lets only staff roles in", () => {
    expect(isManagerRole("STAFF")).toBe(true);
    expect(isManagerRole("DEVELOPER")).toBe(true);
    expect(isManagerRole("SELLER")).toBe(false);
    expect(isManagerRole("CUSTOMER")).toBe(false);
  });

  it("gates ADMIN sections and actions", () => {
    expect(sectionAllowed("STAFF", "orders")).toBe(true);
    expect(sectionAllowed("STAFF", "coupons")).toBe(false);
    expect(canStopCoupons("STAFF")).toBe(false);
    expect(canStopCoupons("ADMIN")).toBe(true);
    expect(atLeast("DEVELOPER", "ADMIN")).toBe(true);
  });
});
