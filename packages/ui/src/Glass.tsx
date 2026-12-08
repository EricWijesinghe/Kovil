import { GlassView, isLiquidGlassAvailable } from "expo-glass-effect";
import type { ReactNode } from "react";
import { Platform, StyleSheet, View, type AccessibilityRole, type StyleProp, type ViewStyle } from "react-native";
import { useReduceTransparency } from "./a11y";
import { blurIntensity, glassFill, glassTier, liquidStyleFor, materialFor, solidFill, splitGlassStyle, type GlassMaterial } from "./glassMaterial";
import { LiquidGlass } from "./LiquidGlass";
import { color, elevation, radius as R } from "./tokens";

const LIQUID = Platform.OS === "ios" && isLiquidGlassAvailable();

/** Soft layered depth under light glass (ADR-030 rev.3). Web uses boxShadow; native uses shadow props. */
const DEPTH = (Platform.OS === "web"
  ? { boxShadow: `0px ${elevation.card.offsetY}px ${elevation.card.radius}px rgba(0,0,0,${elevation.card.opacity})` }
  : { shadowColor: "#000", shadowOffset: { width: 0, height: elevation.card.offsetY }, shadowOpacity: elevation.card.opacity, shadowRadius: elevation.card.radius / 2, elevation: 3 }) as ViewStyle;

export interface GlassProps {
  children?: ReactNode;
  style?: StyleProp<ViewStyle>;
  radius?: number;
  intensity?: number;
  /** Legacy: true means material "thick". Prefer `material`. */
  strong?: boolean | undefined;
  /** thin | regular | thick. Defaults to regular, or thick when `strong` is set. */
  material?: GlassMaterial | undefined;
  /** #RRGGBB hue under the material. Keep text on it at >= 4.5:1 (solid fallback uses it opaque). */
  tint?: string | undefined;
  /** iOS 26 liquid glass reacts to touch. */
  interactive?: boolean | undefined;
  accessibilityRole?: AccessibilityRole | undefined;
}

/**
 * Frosted surface: iOS 26 liquid glass where available, else LiquidGlass (refracting blur, specular, rim, soft depth). Reduce Transparency -> opaque white (tint kept opaque).
 * Shadows are not clipped: decorative layers clip themselves with the radius instead of `overflow: hidden`.
 */
export function Glass({ children, style, radius = R.lg, intensity = 40, strong, material, tint, interactive, accessibilityRole }: GlassProps) {
  const tier = glassTier(useReduceTransparency(), LIQUID);
  const m = materialFor(material, strong);
  const shape = { borderRadius: radius };
  if (tier === "solid") {
    return <View accessibilityRole={accessibilityRole} style={[shape, styles.solid, { backgroundColor: solidFill(tint) }, style]}>{children}</View>;
  }
  if (tier === "liquid") {
    return (
      <GlassView glassEffectStyle={liquidStyleFor(m)} {...(tint === undefined ? {} : { tintColor: tint })} isInteractive={interactive ?? false} {...(accessibilityRole === undefined ? {} : { accessibilityRole })} style={[shape, DEPTH, style]}>
        {children}
      </GlassView>
    );
  }
  const { surface, content } = splitGlassStyle(StyleSheet.flatten(style) ?? {});
  return (
    <LiquidGlass radius={radius} fill={glassFill(m, tint)} blur={blurIntensity(intensity, m)} depth={DEPTH} surface={surface} content={content} accessibilityRole={accessibilityRole}>
      {children}
    </LiquidGlass>
  );
}

const styles = StyleSheet.create({
  solid: { borderWidth: StyleSheet.hairlineWidth, borderColor: color.solidGlassBorder },
});
