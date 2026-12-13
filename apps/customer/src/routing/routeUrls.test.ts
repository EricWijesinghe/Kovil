import { readdirSync } from "node:fs";
import { join, relative } from "node:path";
import { describe, expect, it } from "vitest";
import { collidingUrls, routeUrl } from "./routeUrls";

const APP_DIR = join(__dirname, "../../app");

function routeFiles(dir: string): string[] {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const path = join(dir, entry.name);
    if (entry.isDirectory()) return routeFiles(path);
    return /\.(tsx|ts)$/.test(entry.name) ? [relative(APP_DIR, path)] : [];
  });
}

describe("routeUrl", () => {
  it("drops groups and index, keeps real segments", () => {
    expect(routeUrl("(shop)/orders/index.tsx")).toBe("/orders");
    expect(routeUrl("seller/orders/index.tsx")).toBe("/seller/orders");
    expect(routeUrl("(shop)/(tabs)/index.tsx")).toBe("/");
    expect(routeUrl("(shop)/product/[id].tsx")).toBe("/product/[id]");
  });

  it("ignores layouts and special files", () => {
    expect(routeUrl("seller/_layout.tsx")).toBeNull();
    expect(routeUrl("+html.tsx")).toBeNull();
  });
});

describe("collidingUrls", () => {
  it("reports two groups answering one URL", () => {
    expect(collidingUrls(["(seller)/orders/index.tsx", "(shop)/orders/index.tsx"])).toEqual({
      "/orders": ["(seller)/orders/index.tsx", "(shop)/orders/index.tsx"],
    });
  });

  it("seller mode never shadows a customer URL", () => {
    const sellerCollisions = Object.entries(collidingUrls(routeFiles(APP_DIR))).filter(([, files]) =>
      files.some((f) => f.replace(/\\/g, "/").startsWith("seller/")),
    );
    expect(sellerCollisions).toEqual([]);
  });
});
