import { auditActionKey, grantableConsoleRoles, isAdminAccount } from "./adminAccounts";
import type { AdminUser, Me } from "../api/types";

const user = (over: Partial<AdminUser>): AdminUser => ({
  id: "2",
  displayName: "Kim",
  phoneMasked: null,
  emailMasked: null,
  role: "CUSTOMER",
  status: "ACTIVE",
  twoFactorEnabled: false,
  lastAction: null,
  lastActionAt: null,
  ...over,
});
const me = (role: Me["role"], id = "1"): Me => ({ id, displayName: "Me", role, mfaEnrolled: true });

describe("isAdminAccount", () => {
  it("keeps only console roles", () => {
    expect(isAdminAccount(user({ role: "STAFF" }))).toBe(true);
    expect(isAdminAccount(user({ role: "ADMIN" }))).toBe(true);
    expect(isAdminAccount(user({ role: "SELLER" }))).toBe(false);
    expect(isAdminAccount(user({ role: "CUSTOMER" }))).toBe(false);
  });
});

describe("grantableConsoleRoles", () => {
  it("lets DEVELOPER move a staff account to any other console role", () => {
    expect(grantableConsoleRoles(me("DEVELOPER"), user({ role: "STAFF" }))).toEqual(["FINANCE", "ADMIN", "DEVELOPER"]);
  });

  it("lets ADMIN grant only FINANCE below itself, never ADMIN or DEVELOPER", () => {
    expect(grantableConsoleRoles(me("ADMIN"), user({ role: "STAFF" }))).toEqual(["FINANCE"]);
  });

  it("never lets anyone change their own role", () => {
    expect(grantableConsoleRoles(me("DEVELOPER", "2"), user({ id: "2", role: "STAFF" }))).toEqual([]);
  });
});

describe("auditActionKey", () => {
  it("maps known action codes to their own label key", () => {
    expect(auditActionKey("role.replaced")).toBe("audit.action.role.replaced");
  });

  it("never exposes an unknown raw code", () => {
    expect(auditActionKey("some.internal.code")).toBe("audit.action.other");
  });
});
