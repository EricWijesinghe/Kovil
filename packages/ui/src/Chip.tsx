import { Ionicons } from "@expo/vector-icons";
import { StyleSheet, View } from "react-native";
import { Glass } from "./Glass";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

export function Chip({ label, icon, selected, onPress }: {
  label: string; icon?: keyof typeof Ionicons.glyphMap; selected?: boolean; onPress?: (() => void) | undefined;
}) {
  const fg = selected ? color.brand.onBg : color.text;
  const inner = (
    <View style={styles.row}>
      {icon ? <Ionicons name={icon} size={15} color={fg} /> : null}
      <Txt variant="caption" tone={fg} style={{ fontWeight: "600" }}>{label}</Txt>
    </View>
  );
  return (
    <Press onPress={onPress} accessibilityState={{ selected: !!selected }} accessibilityLabel={label}>
      {selected ? <View style={[styles.pad, styles.on]}>{inner}</View> : <Glass radius={radius.pill} style={styles.pad}>{inner}</Glass>}
    </Press>
  );
}

/** Small status/price badge. */
export function Badge({ label, tone = color.sparkle.bg }: { label: string; tone?: string }) {
  return (
    <View style={[styles.badge, { backgroundColor: tone }]}>
      <Txt variant="caption" tone={color.sparkle.onBg} style={{ fontWeight: "700" }}>{label}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: space.xs + 2 },
  pad: { paddingVertical: space.sm, paddingHorizontal: space.md + 2 },
  on: { backgroundColor: color.brand.bg, borderRadius: radius.pill },
  badge: { alignSelf: "flex-start", borderRadius: radius.pill, paddingHorizontal: space.sm, paddingVertical: 2 },
});
