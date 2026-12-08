import { describe, expect, it, vi } from "vitest";
import { ROLE_PERMISSION_KEYS, normalizeInvitePhone, runInvite, runRoleChange, validateInvitePhone, type StaffApi } from "./logic";

const fakeApi = (overrides: Partial<StaffApi> = {}): StaffApi => ({
  invite: vi.fn(async () => ({ id: "m1" })),
  changeRole: vi.fn(async () => undefined),
  ...overrides,
});

describe("staff phone validation", () => {
  it("accepts E.164 after stripping hand-typed spaces and dashes", () => {
    expect(normalizeInvitePhone("+82 10-1234-5678")).toBe("+821012345678");
    expect(validateInvitePhone("+82 10-1234-5678")).toBeNull();
  });

  it("rejects local-format numbers and garbage", () => {
    expect(validateInvitePhone("010-1234-5678")).toBe("sellerStaff.errors.phoneInvalid");
    expect(validateInvitePhone("")).toBe("sellerStaff.errors.phoneInvalid");
  });
});

describe("invite flow", () => {
  it("sends the normalized phone and role once", async () => {
    const api = fakeApi();
    const result = await runInvite(api, "+82 10-1234-5678", "PRODUCTS");
    expect(result).toEqual({ ok: true });
    expect(api.invite).toHaveBeenCalledOnce();
    expect(api.invite).toHaveBeenCalledWith("+821012345678", "PRODUCTS");
  });

  it("does not call the server for an invalid phone", async () => {
    const api = fakeApi();
    expect(await runInvite(api, "0101", "ORDERS_CS")).toEqual({ ok: false, errorKey: "sellerStaff.errors.phoneInvalid" });
    expect(api.invite).not.toHaveBeenCalled();
  });

  it("maps a server failure to the invite error key", async () => {
    const api = fakeApi({ invite: vi.fn(async () => { throw new Error("409"); }) });
    expect(await runInvite(api, "+821012345678", "PRODUCTS")).toEqual({ ok: false, errorKey: "sellerStaff.errors.inviteFailed" });
  });
});

describe("role change flow", () => {
  it("changes the role of the chosen member", async () => {
    const api = fakeApi();
    expect(await runRoleChange(api, "PRODUCTS", "m1", "ORDERS_CS")).toEqual({ ok: true });
    expect(api.changeRole).toHaveBeenCalledWith("m1", "ORDERS_CS");
  });

  it("skips the call when the role is unchanged", async () => {
    const api = fakeApi();
    expect(await runRoleChange(api, "PRODUCTS", "m1", "PRODUCTS")).toEqual({ ok: true });
    expect(api.changeRole).not.toHaveBeenCalled();
  });

  it("maps a server failure to the role error key", async () => {
    const api = fakeApi({ changeRole: vi.fn(async () => { throw new Error("403"); }) });
    expect(await runRoleChange(api, "PRODUCTS", "m1", "ORDERS_CS")).toEqual({ ok: false, errorKey: "sellerStaff.errors.roleFailed" });
  });
});

describe("role permission labels", () => {
  it("gives settlement and staff management to the representative only", () => {
    const withSettlement = (Object.keys(ROLE_PERMISSION_KEYS) as (keyof typeof ROLE_PERMISSION_KEYS)[]).filter((r) =>
      ROLE_PERMISSION_KEYS[r].includes("settlement"),
    );
    expect(withSettlement).toEqual(["REPRESENTATIVE"]);
  });
});
