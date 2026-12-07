import { GlassTabBar, type TabBarLike } from "@kovil/ui";
import { Tabs } from "expo-router";
import { useCart } from "../../../src/cart/CartProvider";
import { useT } from "../../../src/i18n";

const ICONS = { index: "home", browse: "grid", cart: "bag-handle", profile: "person-circle" } as const;

export default function TabsLayout() {
  const { t } = useT();
  const { count } = useCart();
  return (
    <Tabs
      screenOptions={{ headerShown: false, sceneStyle: { backgroundColor: "transparent" } }}
      tabBar={(p) => <GlassTabBar {...(p as unknown as TabBarLike)} icons={ICONS} />}
    >
      <Tabs.Screen name="index" options={{ title: t("shop.home") }} />
      <Tabs.Screen name="browse" options={{ title: t("shop.browse") }} />
      <Tabs.Screen name="cart" options={{ title: t("shop.cart"), ...(count ? { tabBarBadge: count } : {}) }} />
      <Tabs.Screen name="profile" options={{ title: t("shop.account") }} />
    </Tabs>
  );
}
