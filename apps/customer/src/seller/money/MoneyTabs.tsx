import { Chip, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";

/** Sales and settlement switch shared by the two revenue screens (prototype ptabs). */
export function MoneyTabs({ active }: { active: "sales" | "settlement" }) {
  const { t } = useT();
  return (
    <View style={styles.row}>
      <Chip
        label={t("sellerSales.tabs.sales")}
        selected={active === "sales"}
        onPress={() => router.replace("/(seller)/money/sales")}
      />
      <Chip
        label={t("sellerSales.tabs.settlement")}
        selected={active === "settlement"}
        onPress={() => router.replace("/(seller)/money/settlement")}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
