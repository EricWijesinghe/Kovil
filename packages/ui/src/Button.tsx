import { Ionicons } from "@expo/vector-icons";
import type { ReactNode } from "react";
import { ActivityIndicator, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

export type ButtonKind = "primary" | "pay" | "glass" | "danger";

/** primary: black fill, white label, h50 (guide v1.3 3.1). pay: pink fill, the single checkout CTA. glass: white with a 1.5px black outline (secondary). */
const KIND: Record<ButtonKind, { bg: string; fg: string; border?: string }> = {
  primary: { bg: color.action.bg, fg: color.action.onBg },
  pay: { bg: color.brand.bg, fg: color.brand.onBg },
  glass: { bg: color.light.bg, fg: color.text, border: color.text },
  danger: { bg: color.danger, fg: color.onDanger },
};

export function Button({ label, onPress, kind = "primary", icon, busy, disabled, style, leading }: {
  label: string; onPress?: (() => void) | undefined; kind?: ButtonKind; icon?: keyof typeof Ionicons.glyphMap;
  busy?: boolean; disabled?: boolean; style?: StyleProp<ViewStyle>;
  /** Custom leading glyph. Takes the place of `icon`. */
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
      <View style={[styles.pad, { backgroundColor: bg }, border ? { borderWidth: 1.5, borderColor: border } : null]}>
        {content}
      </View>
    </Press>
  );
}

const styles = StyleSheet.create({
  pad: { minHeight: 50, justifyContent: "center", paddingVertical: space.md, paddingHorizontal: space.xl, borderRadius: radius.xl },
  row: { flexDirection: "row", alignItems: "center", justifyContent: "center", gap: space.sm },
});
