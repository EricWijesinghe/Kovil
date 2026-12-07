import type { ReactNode } from "react";
import { StyleSheet, type StyleProp, type ViewStyle } from "react-native";
import { Glass } from "./Glass";
import { radius, space } from "./tokens";

/** Standard content surface: glass, large radius, comfortable padding. */
export function GlassCard({ children, style, strong }: { children: ReactNode; style?: StyleProp<ViewStyle>; strong?: boolean | undefined }) {
  return (
    <Glass radius={radius.lg} strong={strong} style={[styles.card, style]}>
      {children}
    </Glass>
  );
}

const styles = StyleSheet.create({
  card: { padding: space.lg, gap: space.md },
});
