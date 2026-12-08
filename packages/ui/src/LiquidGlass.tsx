import type { ReactNode } from "react";
import type { AccessibilityRole } from "react-native";
import { Platform, StyleSheet, View, type ViewStyle } from "react-native";
import { BlurView } from "expo-blur";
import { LinearGradient } from "expo-linear-gradient";
import { useReducedMotion } from "react-native-reanimated";
import { ensureLiquidFilter, ensureWebStyle, webCss } from "./webDefs";
import { color, gradient } from "./tokens";

export interface LiquidGlassProps {
  children?: ReactNode;
  /** Corner radius of the glass shape. */
  radius: number;
  /** Translucent fill from glassMaterial (white frost or #RRGGBB tint). */
  fill: string;
  /** Backdrop blur in px (web) or BlurView intensity (native). */
  blur: number;
  /** Outer shadow and layout style (already split from the caller's style). */
  surface?: ViewStyle;
  /** Padding and layout for the content layer above the glass. */
  content?: ViewStyle;
  /** Soft outer depth (box shadow on web, shadow props on native). */
  depth?: ViewStyle;
  accessibilityRole?: AccessibilityRole | undefined;
}

/** Web: rim + specular + liquid refraction layer + slow sheen sweep. Stacked CSS layers, no gradients on native. */
const GLASS_CSS = "@keyframes kovil-shimmer { 0% { transform: translateX(-100%); } 100% { transform: translateX(100%); } }";
// Iridescent rim (rev.5): white edge light with a faint sky-to-violet fringe on the lower and side edges.
const WEB_RIM = "inset 0 1px 0 rgba(255,255,255,0.95), inset 0 0 0 1px rgba(255,255,255,0.6), inset 0 -1px 0 rgba(124,196,255,0.5), inset 1px 0 0 rgba(196,181,253,0.4)";
const WEB_SPECULAR = "radial-gradient(120% 90% at 12% 0%, rgba(255,255,255,0.92) 0%, rgba(255,255,255,0) 50%)";
const WEB_SHEEN = "linear-gradient(105deg, rgba(255,255,255,0) 35%, rgba(255,255,255,0.55) 50%, rgba(255,255,255,0) 65%)";

/**
 * The glass surface used everywhere except iOS 26 (which uses GlassView). Real refraction on web: backdrop blur
 * with saturation, plus an SVG displacement (`#kovil-liquid`) so the backdrop wobbles at the edges. Native: BlurView
 * with a top-left specular LinearGradient. Layers never take touches; the content layer sits above them.
 */
export function LiquidGlass({ children, radius, fill, blur, surface, content, depth, accessibilityRole }: LiquidGlassProps) {
  const reduced = useReducedMotion();
  const shape = { borderRadius: radius } as const;
  if (Platform.OS === "web") {
    ensureLiquidFilter();
    ensureWebStyle("kovil-glass", GLASS_CSS);
    const web = webCss({
      backgroundColor: fill,
      backdropFilter: `blur(${blur}px) saturate(180%)`,
      WebkitBackdropFilter: `blur(${blur}px) saturate(180%)`,
      boxShadow: `${WEB_RIM}, ${(depth as { boxShadow?: string } | undefined)?.boxShadow ?? "none"}`,
    });
    const layer: ViewStyle = { position: "absolute", start: 0, end: 0, top: 0, bottom: 0, ...shape };
    const sweep = reduced ? null : (
      <View pointerEvents="none" style={[layer, { overflow: "hidden" }]}>
        <View style={[StyleSheet.absoluteFill, webCss({ backgroundImage: WEB_SHEEN, animationName: "kovil-shimmer", animationDuration: "7s", animationTimingFunction: "ease-in-out", animationIterationCount: "infinite" })]} />
      </View>
    );
    return (
      <View accessibilityRole={accessibilityRole} style={[shape, web, surface]}>
        <View pointerEvents="none" style={[layer, webCss({ backdropFilter: "url(#kovil-liquid)", WebkitBackdropFilter: "url(#kovil-liquid)", opacity: 0.9 })]} />
        <View pointerEvents="none" style={[layer, webCss({ backgroundImage: WEB_SPECULAR })]} />
        {sweep}
        <View style={[styles.content, content]}>{children}</View>
      </View>
    );
  }
  return (
    <View accessibilityRole={accessibilityRole} style={[shape, depth, styles.rim, { backgroundColor: fill }, surface]}>
      <BlurView intensity={blur} tint="light" style={[StyleSheet.absoluteFill, shape, styles.back]} blurMethod="dimezisBlurViewSdk31Plus" pointerEvents="none" />
      <LinearGradient colors={[gradient.sheen[0], gradient.sheen[1], gradient.sheen[2]]} start={{ x: 0, y: 0 }} end={{ x: 0.7, y: 1 }} style={[StyleSheet.absoluteFill, shape, styles.back]} pointerEvents="none" />
      <View style={[styles.content, content]}>{children}</View>
    </View>
  );
}

const styles = StyleSheet.create({
  rim: { borderWidth: StyleSheet.hairlineWidth, borderColor: color.glassBorder },
  back: { zIndex: 0 },
  content: { position: "relative", zIndex: 1, flexGrow: 1, alignSelf: "stretch" },
});
