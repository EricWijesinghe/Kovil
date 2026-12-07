import { Badge, Press, color } from "@kovil/ui";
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
        {label ? (
          <View style={styles.badge} accessibilityElementsHidden importantForAccessibility="no">
            <Badge label={label} />
          </View>
        ) : null}
      </View>
    </Press>
  );
}

const styles = StyleSheet.create({
  wrap: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  badge: { position: "absolute", top: 2, right: 0 },
});
