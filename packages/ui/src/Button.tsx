import { Ionicons } from "@expo/vector-icons";
import type { ReactNode } from "react";
import { ActivityIndicator, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { Glass } from "./Glass";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

export function Button({ label, onPress, kind = "primary", icon, busy, disabled, style, leading }: {
  label: string; onPress?: (() => void) | undefined; kind?: "primary" | "glass" | "danger"; icon?: keyof typeof Ionicons.glyphMap;
  busy?: boolean; disabled?: boolean; style?: StyleProp<ViewStyle>;
  /** Custom leading glyph (e.g. an animated LiquidFill). Takes the place of `icon`. */
  leading?: ReactNode;
}) {
  const off = disabled || busy;
  // Black CTA (rev.6): white label. Danger fill: white label. Both clear AA (contrast.test.mjs).
  const onFill = kind === "danger" ? color.onDanger : kind === "glass" ? color.text : color.action.onBg;
  const content = (
    <View style={styles.row}>
      {busy ? <ActivityIndicator color={onFill} /> : leading ?? (icon ? (
        <Ionicons name={icon} size={18} color={onFill} />
      ) : null)}
      <Txt variant="bodyLg" tone={onFill}>{label}</Txt>
    </View>
  );
  return (
    <Press onPress={off ? undefined : onPress} disabled={off} haptic={kind === "primary" ? "medium" : "light"}
      accessibilityState={{ disabled: !!off, busy: !!busy }} accessibilityLabel={label} style={[{ opacity: off ? 0.55 : 1 }, style]}>
      {kind === "glass" ? (
        <Glass radius={radius.pill} strong style={styles.pad}>{content}</Glass>
      ) : (
        <View style={[styles.pad, styles.pill, { backgroundColor: kind === "danger" ? color.danger : color.action.bg }]}>
          {content}
        </View>
      )}
    </Press>
  );
}

const styles = StyleSheet.create({
  pad: { minHeight: 48, justifyContent: "center", paddingVertical: space.md + 2, paddingHorizontal: space.xl },
  pill: { borderRadius: radius.pill },
  row: { flexDirection: "row", alignItems: "center", justifyContent: "center", gap: space.sm },
});
