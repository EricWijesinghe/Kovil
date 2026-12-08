import { Ionicons } from "@expo/vector-icons";
import type { ReactNode } from "react";
import { ActivityIndicator, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

export type ButtonKind = "primary" | "pay" | "glass" | "danger";

/** primary: black, the default action. pay: pink, the single checkout CTA. glass: flat secondary (no glass off chrome). */
const KIND: Record<ButtonKind, { bg: string; fg: string; border?: string }> = {
  primary: { bg: color.action.bg, fg: color.action.onBg },
  pay: { bg: color.savings.bg, fg: color.savings.onBg },
  glass: { bg: color.solidGlass, fg: color.text, border: color.solidGlassBorder },
  danger: { bg: color.danger, fg: color.onDanger },
};

export function Button({ label, onPress, kind = "primary", icon, busy, disabled, style, leading }: {
  label: string; onPress?: (() => void) | undefined; kind?: ButtonKind; icon?: keyof typeof Ionicons.glyphMap;
  busy?: boolean; disabled?: boolean; style?: StyleProp<ViewStyle>;
  /** Custom leading glyph (e.g. an animated LiquidFill). Takes the place of `icon`. */
  leading?: ReactNode;
}) {
  const off = disabled || busy;
  const { bg, fg, border } = KIND[kind];
  const content = (
    <View style={styles.row}>
      {busy ? <ActivityIndicator color={fg} /> : leading ?? (icon ? (
        <Ionicons name={icon} size={18} color={fg} />
      ) : null)}
      <Txt variant="bodyLg" tone={fg}>{label}</Txt>
    </View>
  );
  return (
    <Press onPress={off ? undefined : onPress} disabled={off} haptic={kind === "primary" || kind === "pay" ? "medium" : "light"}
      accessibilityState={{ disabled: !!off, busy: !!busy }} accessibilityLabel={label} style={[{ opacity: off ? 0.55 : 1 }, style]}>
      <View style={[styles.pad, { backgroundColor: bg }, border ? { borderWidth: 1, borderColor: border } : null]}>
        {content}
      </View>
    </Press>
  );
}

const styles = StyleSheet.create({
  pad: { minHeight: 48, justifyContent: "center", paddingVertical: space.md + 2, paddingHorizontal: space.xl, borderRadius: radius.pill },
  row: { flexDirection: "row", alignItems: "center", justifyContent: "center", gap: space.sm },
});
