import { Tabs } from "expo-router";
import { useChatUnread } from "../../../src/chat/useChatUnread";
import { ShopTabBar, type ShopTabBarProps } from "../../../src/nav/ShopTabBar";
import { useSession } from "../../../src/session/SessionProvider";

export default function TabsLayout() {
  const { token } = useSession();
  const chatUnread = useChatUnread(token);
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        animation: "fade",
        sceneStyle: { backgroundColor: "transparent" },
      }}
      tabBar={(p) => <ShopTabBar {...(p as unknown as ShopTabBarProps)} chatUnread={chatUnread} />}
    >
      <Tabs.Screen name="index" />
      <Tabs.Screen name="browse" />
      <Tabs.Screen name="community" />
      <Tabs.Screen name="chat" />
      <Tabs.Screen name="cart" options={{ href: null }} />
      <Tabs.Screen name="profile" />
    </Tabs>
  );
}
