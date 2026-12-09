import { Ionicons } from "@expo/vector-icons";
import { StyleSheet, View } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

/**
 * Filter chip. Selected is the pink selection wash (ADR-030 rev.6); unselected is flat, not glass.
 * sub is a small secondary text (e.g. the Korean size beside a US size); strike marks a sold-out option.
 */
export function Chip({ label, icon, dot, sub, selected, strike, onPress }: {
  label: string; icon?: keyof typeof Ionicons.glyphMap; dot?: string | undefined; sub?: string | undefined;
  selected?: boolean; strike?: boolean | undefined; onPress?: (() => void) | undefined;
}) {
  const fg = selected ? color.brand.onBg : color.text;
  return (
    <Press onPress={onPress} accessibilityState={{ selected: !!selected }} accessibilityLabel={label}>
      <View style={[styles.pad, selected ? styles.on : styles.off]}>
        <View style={styles.row}>
          {icon ? <Ionicons name={icon} size={15} color={fg} /> : null}
          {dot ? <View style={[styles.dot, { backgroundColor: dot }]} /> : null}
          <Txt variant="caption" tone={fg} style={[{ fontWeight: "600" }, strike ? styles.strike : null]}>{label}</Txt>
          {sub ? <Txt variant="caption" dim>{sub}</Txt> : null}
        </View>
      </View>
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
  pad: { paddingVertical: space.sm, paddingHorizontal: space.md + 2, borderRadius: radius.pill },
  on: { backgroundColor: color.brand.bg },
  off: { backgroundColor: color.solidGlass, borderWidth: 1, borderColor: color.solidGlassBorder },
  strike: { textDecorationLine: "line-through" },
  dot: { width: 14, height: 14, borderRadius: 7, borderWidth: StyleSheet.hairlineWidth, borderColor: color.solidGlassBorder },
  badge: { alignSelf: "flex-start", borderRadius: radius.pill, paddingHorizontal: space.sm, paddingVertical: 2 },
});
