import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";

/** Flat placeholder fill (ADR-030 rev.3: no gradients). Uses the first stop. Absolutely fills its parent. */
export function GradientFill({ colors, style }: { colors: readonly [string, string]; style?: StyleProp<ViewStyle> }) {
  return <View style={[StyleSheet.absoluteFill, { backgroundColor: colors[0] }, style]} />;
}
