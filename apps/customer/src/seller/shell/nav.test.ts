import { describe, expect, it } from "vitest";
import {
  SELLER_NAV,
  SELLER_SHELL_BREAKPOINT,
  activeSellerNavPath,
  visibleSellerNav,
  isBareSellerRoute,
  showSellerSidebar,
} from "./nav";

const SELLER = "seller";

describe("isBareSellerRoute", () => {
  it("marks onboarding routes as bare", () => {
    expect(isBareSellerRoute([SELLER, "register"])).toBe(true);
    expect(isBareSellerRoute([SELLER, "onboarding", "status"])).toBe(true);
    expect(isBareSellerRoute([SELLER, "money", "payout-account"])).toBe(true);
  });

  it("keeps the rest of the seller center in the shell", () => {
    expect(isBareSellerRoute([SELLER])).toBe(false);
    expect(isBareSellerRoute([SELLER, "money", "status"])).toBe(false);
    expect(isBareSellerRoute([SELLER, "products", "new"])).toBe(false);
  });
});

describe("showSellerSidebar", () => {
  it("shows the sidebar at the 1280px breakpoint and above", () => {
    expect(showSellerSidebar(SELLER_SHELL_BREAKPOINT - 1, [SELLER, "orders"])).toBe(false);
    expect(showSellerSidebar(SELLER_SHELL_BREAKPOINT, [SELLER, "orders"])).toBe(true);
  });

  it("hides the sidebar on onboarding routes even when wide", () => {
    expect(showSellerSidebar(1440, [SELLER, "register"])).toBe(false);
  });
});

describe("activeSellerNavPath", () => {
  it("picks the longest matching path", () => {
    expect(activeSellerNavPath([SELLER, "money", "status"])).toBe("money/status");
    expect(activeSellerNavPath([SELLER, "money"])).toBe("money");
  });

  it("matches nested routes to their parent item", () => {
    expect(activeSellerNavPath([SELLER, "products", "new"])).toBe("products/new");
    expect(activeSellerNavPath([SELLER, "products", "123"])).toBe("products");
  });

  it("highlights the home item only at the seller root", () => {
    expect(activeSellerNavPath([SELLER])).toBe("");
    expect(activeSellerNavPath([SELLER, "orders"])).toBe("orders");
  });

  it("returns null for a route outside the nav", () => {
    expect(activeSellerNavPath([SELLER, "unknown-route", "t1"])).toBeNull();
  });
});

describe("SELLER_NAV", () => {
  it("has unique item paths so every sidebar entry maps to one route", () => {
    const paths = SELLER_NAV.flatMap((group) => group.items.map((item) => item.path));
    expect(new Set(paths).size).toBe(paths.length);
  });
});

describe("visibleSellerNav", () => {
  const paths = (phase2: boolean) => visibleSellerNav(phase2).flatMap((g) => g.items.map((i) => i.path));

  it("hides phase-2 coupons and integration until the flag is on", () => {
    expect(paths(false)).not.toContain("coupons");
    expect(paths(false)).not.toContain("integration");
    expect(paths(true)).toEqual(expect.arrayContaining(["coupons", "integration"]));
  });

  it("keeps the MVP sections either way and never mutates the model", () => {
    expect(paths(false)).toEqual(expect.arrayContaining(["orders", "products", "chat", "returns", "notices", "money"]));
    expect(SELLER_NAV.flatMap((g) => g.items).some((i) => i.path === "coupons")).toBe(true);
  });
});
