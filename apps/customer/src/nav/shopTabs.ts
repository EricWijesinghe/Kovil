/** Customer bottom tabs, left to right (design v1.3, P2-4). Cart is reached from the header, not a tab. */
export const SHOP_TABS = [
  { name: "index", labelKey: "shop.home", icon: "home" },
  { name: "browse", labelKey: "shop.category", icon: "grid" },
  { name: "community", labelKey: "community.tab", icon: "heart" },
  { name: "chat", labelKey: "chat.tab", icon: "chat" },
  { name: "profile", labelKey: "shop.my", icon: "user" },
] as const;

export interface TabItem<R> {
  tab: (typeof SHOP_TABS)[number];
  route: R;
}

/** Pairs each visible tab with its route, in SHOP_TABS order. Routes not listed (cart) are dropped. */
export function tabItems<R extends { name: string }>(routes: readonly R[]): TabItem<R>[] {
  return SHOP_TABS.flatMap((tab) => {
    const route = routes.find((r) => r.name === tab.name);
    return route ? [{ tab, route }] : [];
  });
}
