import { describe, expect, it } from "vitest";
import type { MyAccess } from "./storeApi";
import { canManageStaff, canViewSettlement, capabilitiesOf, validateInvite } from "./staffRules";

const access = (role: MyAccess["role"]): MyAccess => ({ role, permissions: [] });

describe("staff permission rules", () => {
  it("gives the representative settlement and staff management", () => {
    expect(canManageStaff(access("REPRESENTATIVE"))).toBe(true);
    expect(canViewSettlement(access("REPRESENTATIVE"))).toBe(true);
  });

  it("keeps settlement and staff management away from product and order staff", () => {
    expect(canManageStaff(access("PRODUCTS"))).toBe(false);
    expect(canViewSettlement(access("ORDERS_CS"))).toBe(false);
  });

  it("fails closed for an unknown role or a caller with no seller access", () => {
    expect(capabilitiesOf("NONE")).toEqual([]);
    expect(canViewSettlement(access("NONE"))).toBe(false);
  });
});

describe("validateInvite", () => {
  it("accepts a Korean mobile and a known role", () => {
    expect(validateInvite("010-2345-6789", "PRODUCTS")).toEqual({});
  });

  it("rejects a non-mobile number and an unknown role", () => {
    expect(validateInvite("02-123-4567", "PRODUCTS")).toEqual({ phone: "phone" });
    expect(validateInvite("01023456789", "OWNER")).toEqual({ role: "role" });
  });
});
