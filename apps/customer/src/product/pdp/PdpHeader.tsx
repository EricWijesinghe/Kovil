import { Ionicons } from "@expo/vector-icons";
import { Press, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";

/** Product header on white, above the photo (DF P1-3/P1-5): back left; share and cart with its count right. */
export function PdpHeader({ cartCount, onBack, onShare, onCart }: {
  cartCount: number; onBack: () => void; onShare: () => void; onCart: () => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.bar}>
      <Press onPress={onBack} accessibilityRole="button" accessibilityLabel={t("shop.back")} style={styles.btn}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <View style={styles.end}>
        <Press onPress={onShare} accessibilityRole="button" accessibilityLabel={t("shop.share")} style={styles.btn}>
          <Ionicons name="share-outline" size={22} color={color.text} />
        </Press>
        <Press onPress={onCart} accessibilityRole="button" accessibilityLabel={t("pdpx.cartA11y", { count: cartCount })} style={styles.btn}>
          <Ionicons name="bag-outline" size={22} color={color.text} />
          {cartCount > 0 ? (
            <View style={styles.badge}>
              <Txt variant="caption" tone={color.light.bg} style={styles.badgeText}>{cartCount > 99 ? "99+" : String(cartCount)}</Txt>
            </View>
          ) : null}
        </Press>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  bar: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", paddingHorizontal: space.sm, minHeight: 48, backgroundColor: color.light.bg },
  end: { flexDirection: "row", alignItems: "center" },
  btn: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
  badge: { position: "absolute", top: 4, end: 2, minWidth: 16, height: 16, borderRadius: 8, paddingHorizontal: 3, backgroundColor: color.brand.bg, alignItems: "center", justifyContent: "center" },
  badgeText: { fontSize: 10, fontWeight: "700", lineHeight: 12 },
});
