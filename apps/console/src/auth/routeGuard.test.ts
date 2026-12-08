import { screenAllowed } from "./routeGuard";
import { SCREEN_MIN_ROLE, type ScreenKey } from "./policy";
import type { MyPermissions } from "../api/permissions";

const DEV_WITH_FLAGS: MyPermissions = { roles: ["DEVELOPER"], permissions: ["flag:read", "flag:write"] };
const DEV_NO_FLAGS: MyPermissions = { roles: ["DEVELOPER"], permissions: [] };

describe("screenAllowed", () => {
  it("applies the role floor from SCREEN_MIN_ROLE", () => {
    expect(screenAllowed("users", "STAFF", undefined)).toBe(false);
    expect(screenAllowed("users", "ADMIN", undefined)).toBe(true);
    expect(screenAllowed("dashboard", "STAFF", undefined)).toBe(true);
  });

  it("requires flag:read for the flags screen even for DEVELOPER", () => {
    expect(screenAllowed("flags", "DEVELOPER", DEV_WITH_FLAGS)).toBe(true);
    expect(screenAllowed("flags", "DEVELOPER", DEV_NO_FLAGS)).toBe(false);
  });

  it("denies SELLER and CUSTOMER on every console screen", () => {
    const screens = Object.keys(SCREEN_MIN_ROLE) as ScreenKey[];
    for (const key of screens) {
      expect(screenAllowed(key, "SELLER", undefined), key).toBe(false);
      expect(screenAllowed(key, "CUSTOMER", undefined), key).toBe(false);
    }
  });

  it("fails closed while permissions are unknown", () => {
    expect(screenAllowed("flags", "DEVELOPER", undefined)).toBe(false);
  });
});
