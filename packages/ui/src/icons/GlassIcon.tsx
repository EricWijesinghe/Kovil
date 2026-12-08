import { useState, type ReactNode } from "react";
import { Pressable, StyleSheet, View, type GestureResponderEvent } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring, withTiming } from "react-native-reanimated";
import { tap } from "../haptics";
import { color } from "../tokens";
import { Icon } from "./Icon";
import type { IconName } from "./paths";

export type IconTier = "frosted" | "tile" | "jelly";

export interface GlassIconProps {
  readonly name: IconName;
  readonly tier?: IconTier;
  /** Container edge in pt. Tap target never drops below 44 pt. */
  readonly size?: number;
  /** #RRGGBB brand hue for the back shape, glyph and glow. */
  readonly tint?: string;
  /** Accessible name. Omit only when a parent control already labels the icon. */
  readonly label?: string;
  readonly onPress?: () => void;
  readonly children?: ReactNode;
}

const TARGET_MIN = 44;
const RIPPLE_MS = 480;
const SQUASH = { x: 1.08, y: 0.92 };

/** #RRGGBB + alpha to rgba() string, so one tint drives the back shape, glow and jelly fill. */
export function withAlpha(hex: string, alpha: number): string {
  const n = parseInt(hex.slice(1), 16);
  return `rgba(${(n >> 16) & 255},${(n >> 8) & 255},${n & 255},${alpha})`;
}

/**
 * Glass icon container. Tiers: `frosted` (tint back shape under a white frosted front), `tile` (pearl
 * squircle with an embossed white glyph) and `jelly` (translucent tinted glyph with a specular rim).
 * Press: water ripple from the touch point, jelly squash, and a sheen sweep (reduced motion: none).
 */
export function GlassIcon({ name, tier = "frosted", size = 56, tint = color.trust.bg, label, onPress, children }: GlassIconProps) {
  const reduced = useReducedMotion();
  const [origin, setOrigin] = useState({ x: size / 2, y: size / 2 });
  const ripple = useSharedValue(1);
  const squash = useSharedValue(1);
  const sheen = useSharedValue(-1);
  const radius = tier === "tile" ? size * 0.3 : size / 2;
  const box = Math.max(size, TARGET_MIN);

  const squashStyle = useAnimatedStyle(() => ({ transform: [{ scaleX: squash.value }, { scaleY: 2 - squash.value }] }));
  const rippleStyle = useAnimatedStyle(() => ({
    opacity: 0.45 * (1 - ripple.value),
    transform: [{ scale: ripple.value * 1.6 }],
  }));
  const sheenStyle = useAnimatedStyle(() => ({ transform: [{ translateX: sheen.value * size }] }));

  const press = (e: GestureResponderEvent) => {
    if (!onPress) return;
    tap("light");
    setOrigin({ x: e.nativeEvent.locationX, y: e.nativeEvent.locationY });
    if (!reduced) {
      ripple.value = 0;
      ripple.value = withTiming(1, { duration: RIPPLE_MS });
      squash.value = withSequence(withTiming(SQUASH.x, { duration: 90 }), withSpring(1, { damping: 9, stiffness: 220 }));
      sheen.value = -1;
      sheen.value = withTiming(1, { duration: 600 });
    }
    onPress();
  };

  const glyph = tier === "frosted" ? tint : color.solidGlass;
  const body = (
    <Animated.View style={[styles.fill, { width: size, height: size, borderRadius: radius }, squashStyle]}>
      {tier === "frosted" ? (
        <>
          <View style={[styles.back, { backgroundColor: tint, borderRadius: radius * 0.9, shadowColor: tint }]} />
          <View style={[styles.front, { borderRadius: radius }]}>
            <View style={[StyleSheet.absoluteFill, { backgroundColor: "rgba(255,255,255,0.6)" }]} />
          </View>
        </>
      ) : null}
      {tier === "tile" ? (
        <View style={[StyleSheet.absoluteFill, styles.tile, { borderRadius: radius, backgroundColor: tint }]} />
      ) : null}
      {tier === "jelly" ? (
        <View style={[StyleSheet.absoluteFill, styles.jelly, { borderRadius: radius, backgroundColor: withAlpha(tint, 0.85) }]} />
      ) : null}
      {tier === "jelly" ? (
        <>
          <View pointerEvents="none" style={[styles.chromatic, { borderRadius: radius }]} />
          <View pointerEvents="none" style={[styles.spec, { width: size * 0.26, height: size * 0.14, borderRadius: size * 0.07 }]} />
        </>
      ) : null}
      <View style={styles.glyph} pointerEvents="none">
        {tier === "tile" ? <View style={styles.emboss}><Icon name={name} size={size * 0.46} color="rgba(0,0,0,0.18)" /></View> : null}
        <Icon name={name} size={size * 0.46} color={glyph} />
      </View>
      {onPress && !reduced ? (
        <Animated.View pointerEvents="none" style={[styles.sheen, { height: size, width: size * 0.5 }, sheenStyle]}>
          <View style={[StyleSheet.absoluteFill, { backgroundColor: "rgba(255,255,255,0.5)" }]} />
        </Animated.View>
      ) : null}
      {children}
    </Animated.View>
  );

  if (!onPress) return <View accessible={label !== undefined} accessibilityLabel={label} style={{ width: size, height: size }}>{body}</View>;

  return (
    <Pressable
      onPress={press}
      accessibilityRole="button"
      accessibilityLabel={label}
      hitSlop={(box - size) / 2}
      style={[styles.hit, { width: box, height: box }]}
    >
      {body}
      {!reduced ? (
        // eslint-disable-next-line no-restricted-syntax -- touch-origin coordinates are physical, not reading-direction
        <Animated.View pointerEvents="none" style={[styles.ripple, { left: origin.x - size / 2, top: origin.y - size / 2, width: size, height: size, borderRadius: size / 2, borderColor: tint }, rippleStyle]} />
      ) : null}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  hit: { alignItems: "center", justifyContent: "center" },
  fill: { alignItems: "center", justifyContent: "center", overflow: "hidden" },
  back: { position: "absolute", start: 4, top: 6, end: -2, bottom: -2, opacity: 0.92, shadowOpacity: 0.3, shadowRadius: 14, shadowOffset: { width: 0, height: 6 } },
  front: { position: "absolute", top: 0, start: 0, end: 0, bottom: 0, backgroundColor: "rgba(255,255,255,0.62)", borderWidth: 1.5, borderColor: "rgba(255,255,255,0.95)", overflow: "hidden" },
  tile: { borderWidth: 1.5, borderColor: "rgba(255,255,255,0.9)" },
  jelly: { borderWidth: 1.5, borderColor: "rgba(255,255,255,0.95)" },
  glyph: { alignItems: "center", justifyContent: "center" },
  emboss: { position: "absolute", top: 1.5, start: 1.5 },
  sheen: { position: "absolute", top: 0, start: 0 },
  ripple: { position: "absolute", borderWidth: 1.5 },
  chromatic: { position: "absolute", top: 0, start: 0, end: 0, bottom: 0, margin: 1, borderWidth: 1.5, borderColor: "rgba(255,179,230,0.75)" },
  spec: { position: "absolute", top: "14%", start: "20%", backgroundColor: "rgba(255,255,255,0.92)", transform: [{ rotate: "-25deg" }] },
});
