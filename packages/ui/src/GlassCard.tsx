import type { ReactNode } from "react";
import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { color, radius, space } from "./tokens";

/** Content card: flat white surface with a hairline border. Glass is chrome-only (header, tab bar, sheets, buy bar; ADR-030 rev.6). */
// shortcut: `strong` is a legacy no-op kept so ~10 callers compile, remove it once they drop the prop.
export function GlassCard({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle>; strong?: boolean | undefined }) {
  return <View style={[styles.card, style]}>{children}</View>;
}

const styles = StyleSheet.create({
  card: {
    padding: space.lg,
    gap: space.md,
    borderRadius: radius.lg,
    backgroundColor: color.solidGlass,
    borderWidth: 1,
    borderColor: color.solidGlassBorder,
  },
});
