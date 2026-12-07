import { BlurView } from "expo-blur";
import { GlassView, isLiquidGlassAvailable } from "expo-glass-effect";
import { LinearGradient } from "expo-linear-gradient";
import type { ReactNode } from "react";
import { Platform, StyleSheet, View, type AccessibilityRole, type StyleProp, type ViewStyle } from "react-native";
import { useReduceTransparency } from "./a11y";
import { color, gradient, radius as R } from "./tokens";

const LIQUID = Platform.OS === "ios" && isLiquidGlassAvailable();

export interface GlassProps {
  children?: ReactNode;
  style?: StyleProp<ViewStyle>;
  radius?: number;
  intensity?: number;
  strong?: boolean | undefined;
  /** iOS 26 liquid glass reacts to touch. */
  interactive?: boolean | undefined;
  accessibilityRole?: AccessibilityRole | undefined;
}

/**
 * Frosted surface: iOS 26 liquid glass where available, else a backdrop blur (CSS backdrop-filter on web)
 * with a specular sheen and hairline rim. Reduce Transparency -> solid.
 */
export function Glass({ children, style, radius = R.lg, intensity = 40, strong, interactive, accessibilityRole }: GlassProps) {
  const solid = useReduceTransparency();
  const shape = { borderRadius: radius, overflow: "hidden" as const };
  if (solid) return <View accessibilityRole={accessibilityRole} style={[shape, styles.solid, style]}>{children}</View>;
  if (LIQUID) {
    return (
      <GlassView glassEffectStyle={strong ? "regular" : "clear"} isInteractive={interactive ?? false} accessibilityRole={accessibilityRole} style={[shape, style]}>
        {children}
      </GlassView>
    );
  }
  return (
    <View accessibilityRole={accessibilityRole} style={[shape, styles.rim, { backgroundColor: strong ? color.glassStrong : color.glass }, style]}>
      {/* Decorative layer: never takes touches, and children are positioned so they paint above it on web. */}
      <BlurView intensity={intensity} tint="dark" style={StyleSheet.absoluteFill} blurMethod="dimezisBlurViewSdk31Plus" pointerEvents="none" />
      <LinearGradient colors={gradient.sheen} start={{ x: 0, y: 0 }} end={{ x: 0.4, y: 1 }} style={StyleSheet.absoluteFill} pointerEvents="none" />
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  rim: { borderWidth: StyleSheet.hairlineWidth * 2, borderColor: color.glassBorder },
  solid: { backgroundColor: "#221B52", borderWidth: 1, borderColor: "#3B3380" },
});
