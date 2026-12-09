import { Press, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { badgeLabel } from "./inboxModel";
import { useUnreadCount } from "./useUnreadCount";

/** Header bell with unread count. Static badge: count changes are not animated, so reduce-motion needs nothing. */
export function BellBadge({ token }: { token: string | undefined }) {
  const { t } = useT();
  const label = badgeLabel(useUnreadCount(token));
  return (
    <Press
      onPress={() => router.push("/inbox")}
      accessibilityRole="button"
      accessibilityLabel={label ? t("inbox.bell.withCount", { count: label }) : t("inbox.bell")}
    >
      <View style={styles.wrap}>
        <Ionicons name="notifications-outline" size={24} color={color.text} />
        {label ? <View style={styles.dot} accessibilityElementsHidden importantForAccessibility="no" /> : null}
      </View>
    </Press>
  );
}

const styles = StyleSheet.create({
  wrap: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  // Prototype v1.3 .ib0 .dot: unread is a 6px pink dot on the bell; the count lives in the inbox.
  dot: { position: "absolute", top: 8, end: 8, width: 6, height: 6, borderRadius: 3, backgroundColor: color.brand.bg },
});
