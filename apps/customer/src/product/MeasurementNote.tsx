import { color, Icon, radius, space, Txt } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { SizeRow } from "../api/types";
import { useT } from "../i18n";
import { hasMeasurements } from "./measurements";

/** Small Measured pill when the seller entered measurements; otherwise a note that the detail images hold the size basis. */
export function MeasurementNote({ sizeChart }: { sizeChart: readonly SizeRow[] }) {
  const { t } = useT();
  if (!hasMeasurements(sizeChart)) return <Txt variant="caption" faint>{t("shop.sizeBasisImages")}</Txt>;
  return (
    <View style={styles.pill} accessibilityLabel={t("shop.measured")}>
      <Icon name="size-ruler" size={12} color={color.text} />
      <Txt variant="caption">{t("shop.measured")}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  pill: {
    flexDirection: "row", alignItems: "center", alignSelf: "flex-start", gap: space.xs / 2,
    borderWidth: 1, borderColor: color.glassBorder, borderRadius: radius.pill,
    paddingHorizontal: space.sm, paddingVertical: space.xs / 2,
  },
});
