import type { ReactNode } from "react";
import { StyleSheet, View, type AccessibilityRole, type StyleProp, type ViewStyle } from "react-native";
import { color, radius as R } from "./tokens";

export interface GlassProps {
  children?: ReactNode;
  style?: StyleProp<ViewStyle>;
  radius?: number;
  /** Legacy, ignored: the surface is flat (P3). Kept so existing callers compile. */
  intensity?: number;
  /** Legacy, ignored: the surface is flat (P3). */
  strong?: boolean | undefined;
  /** Legacy, ignored: the surface is flat (P3). */
  material?: "thin" | "regular" | "thick" | undefined;
  /** Fill colour override (#RRGGBB). Default white. */
  tint?: string | undefined;
  /** Legacy, ignored: no touch refraction on a flat surface. */
  interactive?: boolean | undefined;
  accessibilityRole?: AccessibilityRole | undefined;
}

/**
 * Flat chrome surface: white (or `tint`) fill with a 1px hairline. No blur, gradient, translucency or shadow (P3, guide v1.3 2.4).
 * shortcut: name kept from the glass era so ~200 call sites compile; rename to Surface in one pass when touching them.
 */
export function Glass({ children, style, radius = R.lg, tint, accessibilityRole }: GlassProps) {
  return (
    <View accessibilityRole={accessibilityRole} style={[styles.surface, { borderRadius: radius, backgroundColor: tint ?? color.light.bg }, style]}>
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  surface: { borderWidth: StyleSheet.hairlineWidth, borderColor: color.line },
});
