import { hasPermission } from "./permissions";

describe("hasPermission", () => {
  it("is true only for a granted code", () => {
    const perms = { roles: ["DEVELOPER"], permissions: ["flag:read", "flag:write"] };
    expect(hasPermission(perms, "flag:read")).toBe(true);
    expect(hasPermission(perms, "role:grant")).toBe(false);
  });

  it("fails closed while permissions are unknown", () => {
    expect(hasPermission(undefined, "flag:read")).toBe(false);
  });
});
