import { LinearGradient } from "expo-linear-gradient";
import { StyleSheet, type StyleProp, type ViewStyle } from "react-native";

/** Diagonal two-stop fill for placeholder art (hero slides, tile fallbacks). Absolutely fills its parent. */
export function GradientFill({ colors, style }: { colors: readonly [string, string]; style?: StyleProp<ViewStyle> }) {
  return <LinearGradient colors={colors} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={[StyleSheet.absoluteFill, style]} />;
}
