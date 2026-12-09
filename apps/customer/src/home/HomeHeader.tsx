import { color, KovilLogo, Press, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { StyleSheet, Text, View } from "react-native";
import { useCart } from "../cart/CartProvider";
import { useT } from "../i18n";
import { LanguageChip } from "../i18n/LanguageChip";
import { BellBadge } from "../inbox/BellBadge";
import { useSession } from "../session/SessionProvider";
import { cartBadgeLabel } from "./cartBadge";

const LOGO_WIDTH = 96;
const BAG_SIZE = 24;

/** Home header (design v1.3, P2-5): logo left; EN chip, cart with count, notifications right. */
export function HomeHeader() {
  const { t } = useT();
  const { token } = useSession();
  const { count } = useCart();
  const badge = cartBadgeLabel(count);
  return (
    <View style={styles.row}>
      <KovilLogo width={LOGO_WIDTH} />
      <View style={styles.actions}>
        <LanguageChip />
        <Press
          onPress={() => router.push("/(shop)/(tabs)/cart")}
          accessibilityRole="button"
          accessibilityLabel={t("shop.cart")}
        >
          <View>
            <Ionicons name="bag-outline" size={BAG_SIZE} color={color.text} />
            {badge ? (
              <View style={styles.badge} accessibilityElementsHidden importantForAccessibility="no">
                <Text style={styles.badgeText}>{badge}</Text>
              </View>
            ) : null}
          </View>
        </Press>
        <BellBadge token={token} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  actions: { flexDirection: "row", alignItems: "center", gap: space.md },
  badge: {
    position: "absolute",
    top: -4,
    end: -6,
    minWidth: 16,
    height: 16,
    borderRadius: 8,
    paddingHorizontal: 4,
    backgroundColor: color.brand.bg,
    alignItems: "center",
    justifyContent: "center",
  },
  badgeText: { fontSize: 10, fontWeight: "700", color: color.action.onBg },
});
