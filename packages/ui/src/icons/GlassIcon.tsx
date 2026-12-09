import type { ReactNode } from "react";
import { Pressable, StyleSheet, View } from "react-native";
import { tap } from "../haptics";
import { color, radius } from "../tokens";
import { Icon } from "./Icon";
import type { IconName } from "./paths";

// Legacy tiers: all render the same flat tile now (P3). Kept so the tier prop still compiles.
export type IconTier = "frosted" | "tile" | "jelly";

export interface GlassIconProps {
  readonly name: IconName;
  readonly tier?: IconTier;
  /** Container edge in pt. Tap target never drops below 44 pt. */
  readonly size?: number;
  /** #RRGGBB glyph colour. */
  readonly tint?: string;
  /** Accessible name. Omit only when a parent control already labels the icon. */
  readonly label?: string;
  readonly onPress?: () => void;
  readonly children?: ReactNode;
}

const TARGET_MIN = 44;

/** #RRGGBB + alpha to rgba() string. */
export function withAlpha(hex: string, alpha: number): string {
  const n = parseInt(hex.slice(1), 16);
  return `rgba(${(n >> 16) & 255},${(n >> 8) & 255},${n & 255},${alpha})`;
}

/** Flat icon tile: grey square, hairline, glyph in `tint`. No gloss, glow, ripple or shadow (P3). */
export function GlassIcon({ name, size = 56, tint = color.trust.bg, label, onPress, children }: GlassIconProps) {
  const box = Math.max(size, TARGET_MIN);
  const body = (
    <View style={[styles.tile, { width: size, height: size }]}>
      <Icon name={name} size={size * 0.46} color={tint} />
      {children}
    </View>
  );
  if (!onPress) return <View accessible={label !== undefined} accessibilityLabel={label}>{body}</View>;
  return (
    <Pressable
      onPress={() => { tap("light"); onPress(); }}
      accessibilityRole="button"
      accessibilityLabel={label}
      style={[styles.hit, { width: box, height: box }]}
    >
      {body}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  hit: { alignItems: "center", justifyContent: "center" },
  tile: {
    alignItems: "center",
    justifyContent: "center",
    borderRadius: radius.lg,
    backgroundColor: color.surface.calm.bg,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: color.line,
  },
});
