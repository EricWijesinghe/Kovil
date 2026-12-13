import { Ionicons } from "@expo/vector-icons";
import { color } from "@kovil/ui";
import { Tabs } from "expo-router";
import type { ColorValue } from "react-native";
import { useT } from "../../../src/i18n";

type IconName = keyof typeof Ionicons.glyphMap;
const icon =
  (name: IconName) =>
  ({ color: tint, size }: { color: ColorValue; size: number }) => (
    <Ionicons name={name} color={typeof tint === "string" ? tint : color.text} size={size} />
  );

/** Flat white tab bar with a hairline (no blur or shadow). */
export default function TabsLayout() {
  const { t } = useT();
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: color.text,
        tabBarInactiveTintColor: color.textFaint,
        tabBarStyle: {
          backgroundColor: color.light.bg,
          borderTopColor: color.line,
          borderTopWidth: 1,
          elevation: 0,
          shadowOpacity: 0,
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{ title: t("tab.home"), tabBarIcon: icon("grid-outline"), tabBarButtonTestID: "tab-home" }}
      />
      <Tabs.Screen
        name="queues"
        options={{
          title: t("tab.queues"),
          tabBarIcon: icon("file-tray-full-outline"),
          tabBarButtonTestID: "tab-queues",
        }}
      />
      <Tabs.Screen
        name="search"
        options={{
          title: t("tab.search"),
          tabBarIcon: icon("search-outline"),
          tabBarButtonTestID: "tab-search",
        }}
      />
      <Tabs.Screen
        name="more"
        options={{
          title: t("tab.more"),
          tabBarIcon: icon("ellipsis-horizontal"),
          tabBarButtonTestID: "tab-more",
        }}
      />
    </Tabs>
  );
}
