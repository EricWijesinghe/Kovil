import { atLeast, canManageSellerCoupons, canSeeSetting, isConsoleRole, mayAssignRole, mayEditUserRole } from "./policy";

describe("role hierarchy", () => {
  it("orders DEVELOPER > ADMIN > STAFF", () => {
    expect(atLeast("DEVELOPER", "ADMIN")).toBe(true);
    expect(atLeast("ADMIN", "STAFF")).toBe(true);
    expect(atLeast("STAFF", "ADMIN")).toBe(false);
    expect(atLeast("SELLER", "STAFF")).toBe(false);
  });

  it("admits only STAFF, ADMIN, DEVELOPER to the console", () => {
    expect(isConsoleRole("CUSTOMER")).toBe(false);
    expect(isConsoleRole("SELLER")).toBe(false);
    expect(isConsoleRole("STAFF")).toBe(true);
  });
});

describe("settings gate", () => {
  it("hides critical settings from ADMIN and STAFF", () => {
    expect(canSeeSetting("ADMIN", true)).toBe(false);
    expect(canSeeSetting("STAFF", true)).toBe(false);
    expect(canSeeSetting("DEVELOPER", true)).toBe(true);
  });

  it("shows non-critical settings to ADMIN and DEVELOPER only", () => {
    expect(canSeeSetting("ADMIN", false)).toBe(true);
    expect(canSeeSetting("STAFF", false)).toBe(false);
  });
});

describe("role grants", () => {
  it("ADMIN (총괄) can add admins but never grants DEVELOPER", () => {
    expect(mayAssignRole("ADMIN", "STAFF", "ADMIN")).toBe(true);
    expect(mayAssignRole("ADMIN", "CUSTOMER", "ADMIN")).toBe(true);
    expect(mayAssignRole("ADMIN", "STAFF", "DEVELOPER")).toBe(false);
  });

  it("ADMIN can grant STAFF and cannot touch a peer ADMIN", () => {
    expect(mayAssignRole("ADMIN", "CUSTOMER", "STAFF")).toBe(true);
    expect(mayAssignRole("ADMIN", "ADMIN", "STAFF")).toBe(false);
    expect(mayAssignRole("ADMIN", "DEVELOPER", "STAFF")).toBe(false);
  });

  it("DEVELOPER can grant any role", () => {
    expect(mayAssignRole("DEVELOPER", "ADMIN", "DEVELOPER")).toBe(true);
  });

  it("nobody edits their own role", () => {
    const self = { id: "7", role: "STAFF" as const };
    expect(mayEditUserRole("DEVELOPER", "7", self, "ADMIN")).toBe(false);
    expect(mayEditUserRole("DEVELOPER", "8", self, "ADMIN")).toBe(true);
  });
});

describe("seller coupon review gate", () => {
  it("allows ADMIN and DEVELOPER only", () => {
    expect(canManageSellerCoupons("ADMIN")).toBe(true);
    expect(canManageSellerCoupons("DEVELOPER")).toBe(true);
    expect(canManageSellerCoupons("STAFF")).toBe(false);
  });
});
