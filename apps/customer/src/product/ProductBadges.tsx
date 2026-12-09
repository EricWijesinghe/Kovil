import { color, Icon, radius, space, Txt } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";

/** NEW and BEST sparkle pills shown above the product title. */
export function ProductBadges({ isNew, isBest }: { isNew: boolean; isBest: boolean }) {
  const { t } = useT();
  if (!isNew && !isBest) return null;
  return (
    <View style={styles.row}>
      {isNew ? <Pill label={t("shop.badgeNew")} tone={color.warning.bg} /> : null}
      {isBest ? <Pill label={t("shop.badgeBest")} tone={color.action.text} /> : null}
    </View>
  );
}

function Pill({ label, tone }: { label: string; tone: string }) {
  return (
    <View style={[styles.pill, { borderColor: tone }]} accessibilityLabel={label}>
      <Icon name="sparkle" size={12} color={tone} />
      <Txt variant="caption">{label}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", gap: space.xs },
  pill: { flexDirection: "row", alignItems: "center", gap: space.xs / 2, borderWidth: 1, borderRadius: radius.pill, paddingHorizontal: space.sm, paddingVertical: space.xs / 2, backgroundColor: "rgba(255,255,255,0.7)" },
});
