import { Ionicons } from "@expo/vector-icons";
import { KovilLogo, Press, Txt, color, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { otherSellerLocale, parseSellerLocale, writeAppMode } from "../../sellerMode/modeStore";

/**
 * Seller mode header (prototype s-today-mobile `.smh`): logo, black "Seller" chip, then the language switch
 * and the way back to shopping. The customer app keeps its own language when the seller switches here.
 */
export function SellerModeBar() {
  const { t, locale, setLocale } = useT();
  const next = otherSellerLocale(parseSellerLocale(locale));
  const nextName = t(`sellerMode.languageName.${next}`);
  const toShop = () => {
    writeAppMode("shop");
    router.replace("/(shop)/(tabs)/profile");
  };
  return (
    <View style={styles.bar} accessibilityRole="header">
      <KovilLogo width={72} />
      <View style={styles.chip}>
        <Txt variant="caption" tone={color.light.bg} style={styles.chipText}>{t("sellerMode.chip")}</Txt>
      </View>
      <View style={styles.spacer} />
      <Press
        onPress={() => setLocale(next)}
        accessibilityRole="button"
        accessibilityLabel={t("sellerMode.switchLanguage", { language: nextName })}
        style={styles.action}
      >
        <Ionicons name="globe-outline" size={18} color={color.ink} />
        <Txt variant="caption" tone={color.ink}>{nextName}</Txt>
      </Press>
      <Press onPress={toShop} accessibilityRole="button" accessibilityLabel={t("sellerMode.toShop")} style={styles.action}>
        <Ionicons name="bag-outline" size={18} color={color.ink} />
        <Txt variant="caption" tone={color.ink}>{t("sellerMode.toShop")}</Txt>
      </Press>
    </View>
  );
}

const styles = StyleSheet.create({
  bar: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.sm,
    paddingHorizontal: space.lg,
    paddingVertical: space.sm,
    backgroundColor: color.light.bg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: color.line,
  },
  chip: { backgroundColor: color.ink, borderRadius: radius.pill, paddingHorizontal: space.sm, paddingVertical: 2 },
  chipText: { fontWeight: "700" },
  spacer: { flex: 1 },
  action: { flexDirection: "row", alignItems: "center", gap: space.xs, paddingVertical: space.xs, paddingHorizontal: space.sm },
});
