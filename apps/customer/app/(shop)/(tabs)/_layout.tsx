import { LiquidTabBar, type LiquidTabBarProps } from "@kovil/ui";
import { Tabs } from "expo-router";
import { useCart } from "../../../src/cart/CartProvider";
import { useT } from "../../../src/i18n";

const ICONS = {
  index: "home",
  browse: "grid",
  community: "heart",
  cart: "bag",
  chat: "chat",
  profile: "user",
} as const;

export default function TabsLayout() {
  const { t } = useT();
  const { count } = useCart();
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        animation: "fade",
        sceneStyle: { backgroundColor: "transparent" },
      }}
      tabBar={(p) => <LiquidTabBar {...(p as unknown as LiquidTabBarProps)} icons={ICONS} />}
    >
      <Tabs.Screen name="index" options={{ title: t("shop.home") }} />
      <Tabs.Screen name="browse" options={{ title: t("category.title") }} />
      <Tabs.Screen name="community" options={{ title: t("community.tab") }} />
      <Tabs.Screen name="chat" options={{ title: t("chat.tab") }} />
      <Tabs.Screen
        name="cart"
        options={{ title: t("shop.cart"), ...(count ? { tabBarBadge: count } : {}) }}
      />
      <Tabs.Screen name="profile" options={{ title: t("shop.account") }} />
    </Tabs>
  );
}
