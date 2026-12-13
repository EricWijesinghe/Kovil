import { accountRoleLabelKey, auditActionKey, canAddAdmins, grantableRoleOptions, isAdminAccount, optionKey } from "./adminAccounts";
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
  staffPreset: null,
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

describe("grantableRoleOptions", () => {
  const keys = (m: Me, u: AdminUser) => grantableRoleOptions(m, u).map(optionKey);

  it("lets DEVELOPER move a staff account to any other grant, presets included", () => {
    expect(keys(me("DEVELOPER"), user({ role: "STAFF" }))).toEqual([
      "STAFF:REVIEW",
      "STAFF:CS",
      "FINANCE",
      "ADMIN",
      "DEVELOPER",
    ]);
  });

  it("hides the staff preset the account already holds", () => {
    expect(keys(me("DEVELOPER"), user({ role: "STAFF", staffPreset: "CS" }))).not.toContain("STAFF:CS");
  });

  it("lets ADMIN add admins, presets and FINANCE, but never grant DEVELOPER", () => {
    expect(keys(me("ADMIN"), user({ role: "STAFF" }))).toEqual(["STAFF:REVIEW", "STAFF:CS", "FINANCE", "ADMIN"]);
  });

  it("never lets ADMIN change a peer ADMIN or a DEVELOPER account", () => {
    expect(keys(me("ADMIN"), user({ role: "ADMIN" }))).toEqual([]);
    expect(keys(me("ADMIN"), user({ role: "DEVELOPER" }))).toEqual([]);
  });

  it("never lets anyone change their own role", () => {
    expect(keys(me("DEVELOPER", "2"), user({ id: "2", role: "STAFF" }))).toEqual([]);
  });
});

describe("accountRoleLabelKey", () => {
  it("shows the preset for STAFF and the role otherwise", () => {
    expect(accountRoleLabelKey(user({ role: "STAFF", staffPreset: "REVIEW" }))).toBe("adminAccounts.preset.REVIEW");
    expect(accountRoleLabelKey(user({ role: "STAFF" }))).toBe("roles.STAFF");
    expect(accountRoleLabelKey(user({ role: "FINANCE" }))).toBe("roles.FINANCE");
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

describe("canAddAdmins", () => {
  it("lets DEVELOPER and ADMIN (총괄) add admins, nobody else", () => {
    expect(canAddAdmins("DEVELOPER")).toBe(true);
    expect(canAddAdmins("ADMIN")).toBe(true);
    expect(canAddAdmins("FINANCE")).toBe(false);
    expect(canAddAdmins("STAFF")).toBe(false);
  });
});
