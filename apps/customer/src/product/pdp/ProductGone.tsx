import { Ionicons } from "@expo/vector-icons";
import { Button, Press, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";

/** c-error (removed or hidden product, 404/410): plain message and a way on to similar items. Not a network error. */
export function ProductGone() {
  const { t } = useT();
  return (
    <View style={styles.page}>
      <Press onPress={() => router.back()} accessibilityRole="button" accessibilityLabel={t("shop.back")} style={styles.back}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <View style={styles.body}>
        <Ionicons name="bag-remove-outline" size={48} color={color.textDim} />
        <Txt variant="title" style={styles.center}>{t("pdpx.gone.title")}</Txt>
        <Txt variant="body" dim style={styles.center}>{t("pdpx.gone.body")}</Txt>
        <Button label={t("pdpx.gone.similar")} onPress={() => router.replace("/(shop)/(tabs)/browse" as never)} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  page: { flex: 1, backgroundColor: color.light.bg },
  body: { flex: 1, alignItems: "center", justifyContent: "center", gap: space.md, paddingHorizontal: space.xl },
  back: { width: 44, height: 44, alignItems: "center", justifyContent: "center", marginStart: space.sm },
  center: { textAlign: "center" },
});
