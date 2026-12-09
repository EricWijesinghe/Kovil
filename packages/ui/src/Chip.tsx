import { Ionicons } from "@expo/vector-icons";
import { StyleSheet, View } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

/** Filter chip. Selected is the pink selection wash (ADR-030 rev.6); unselected is a flat white outline. `strike` marks sold-out options; `dot` is a colour swatch. */
export function Chip({ label, icon, dot, selected, onPress, strike }: {
  label: string; icon?: keyof typeof Ionicons.glyphMap; dot?: string | undefined; selected?: boolean; onPress?: (() => void) | undefined; strike?: boolean;
}) {
  const fg = selected ? color.brand.onBg : color.text;
  return (
    <Press onPress={onPress} accessibilityState={{ selected: !!selected }} accessibilityLabel={label}>
      <View style={[styles.pad, selected ? styles.on : styles.off]}>
        <View style={styles.row}>
          {icon ? <Ionicons name={icon} size={15} color={fg} /> : null}
          {dot ? <View style={[styles.dot, { backgroundColor: dot }]} /> : null}
          <Txt variant="caption" tone={fg} style={[{ fontWeight: "600" }, strike ? styles.strike : null]}>{label}</Txt>
        </View>
      </View>
    </Press>
  );
}

/** Small status/price badge. */
export function Badge({ label, tone = color.brand.bg }: { label: string; tone?: string }) {
  return (
    <View style={[styles.badge, { backgroundColor: tone }]}>
      <Txt variant="caption" tone={color.brand.onBg} style={{ fontWeight: "700" }}>{label}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: space.xs + 2 },
  pad: { paddingVertical: space.sm, paddingHorizontal: space.md + 2, borderRadius: radius.pill },
  on: { backgroundColor: color.brand.bg },
  off: { backgroundColor: color.light.bg, borderWidth: 1, borderColor: color.lineStrong },
  strike: { textDecorationLine: "line-through" },
  dot: { width: 14, height: 14, borderRadius: 7, borderWidth: StyleSheet.hairlineWidth, borderColor: color.lineStrong },
  badge: { alignSelf: "flex-start", borderRadius: radius.pill, paddingHorizontal: space.sm, paddingVertical: 2 },
});
