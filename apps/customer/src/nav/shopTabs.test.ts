import { describe, expect, it } from "vitest";
import { SHOP_TABS, tabItems } from "./shopTabs";

const ROUTES = ["index", "browse", "community", "chat", "cart", "profile"].map((name) => ({
  key: `${name}-key`,
  name,
}));

describe("customer tab bar", () => {
  it("shows Home, Category, Community, Chat, My in that order", () => {
    expect(SHOP_TABS.map((t) => t.labelKey)).toEqual([
      "shop.home",
      "shop.category",
      "community.tab",
      "chat.tab",
      "shop.my",
    ]);
  });

  it("hides the cart route: it is reached from the header, not the bar", () => {
    const items = tabItems(ROUTES);
    expect(items.map((i) => i.route.name)).toEqual(["index", "browse", "community", "chat", "profile"]);
    expect(items.some((i) => i.route.name === "cart")).toBe(false);
  });

  it("keeps each route key so presses navigate to the right screen", () => {
    expect(tabItems(ROUTES)[3]?.route.key).toBe("chat-key");
  });
});
