import type { ReactNode } from "react";
import { useRef } from "react";
import { Pressable, StyleSheet, type LayoutChangeEvent, type PressableProps, type StyleProp, type ViewStyle } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSpring, withTiming } from "react-native-reanimated";
import { tap, type HapticKind } from "./haptics";
import { DURATION, highlightOpacity, jellyScale, RIPPLE_MS, rippleMaxRadius, SPRING_PRESETS, transitionFor } from "./motion";
import { color } from "./tokens";

export { tap } from "./haptics";

const APressable = Animated.createAnimatedComponent(Pressable);
const RIPPLE_ALPHA = 0.14;

/**
 * Pressable with watery feedback (rev.4): a jelly squash on the snappy spring that overshoots back on the bouncy
 * spring, a ripple spreading from the touch point, an ink highlight, and a haptic tick. Reduced motion keeps the
 * control still and shows colour only. `highlight={false}` for text-only links.
 */
export function Press({ children, style, onPress, haptic = "light", highlight = true, accessibilityState, ...rest }: Omit<PressableProps, "style" | "children"> & {
  children: ReactNode; style?: StyleProp<ViewStyle>; haptic?: HapticKind | false; highlight?: boolean;
}) {
  // RN-web 0.21 does not emit aria-checked/selected/expanded from accessibilityState; set them explicitly below.
  const reduced = useReducedMotion();
  const sx = useSharedValue(1);
  const sy = useSharedValue(1);
  const h = useSharedValue(0);
  const rx = useSharedValue(0);
  const ry = useSharedValue(0);
  const rr = useSharedValue(0);
  const ro = useSharedValue(0);
  const size = useRef({ w: 0, h: 0 });
  const a = useAnimatedStyle(() => ({ transform: [{ scaleX: sx.value }, { scaleY: sy.value }] }));
  const hl = useAnimatedStyle(() => ({ opacity: h.value }));
  const ripple = useAnimatedStyle(() => ({
    left: rx.value - rr.value, top: ry.value - rr.value, width: rr.value * 2, height: rr.value * 2, borderRadius: rr.value, opacity: ro.value,
  }));
  const borderRadius = StyleSheet.flatten(style)?.borderRadius ?? 0;

  const squash = (pressed: boolean) => {
    const target = jellyScale(pressed, !!reduced);
    const spring = pressed ? SPRING_PRESETS.snappy : SPRING_PRESETS.bouncy;
    sx.value = withSpring(target.x, spring);
    sy.value = withSpring(target.y, spring);
    const t = transitionFor("snappy", !!reduced);
    h.value = withTiming(highlightOpacity(pressed), { duration: t.kind === "fade" ? t.ms : DURATION.fast });
  };

  const spread = (x: number, y: number) => {
    if (reduced) return;
    rx.value = x;
    ry.value = y;
    rr.value = 0;
    ro.value = RIPPLE_ALPHA;
    const maxR = rippleMaxRadius(x, y, size.current.w, size.current.h);
    rr.value = withTiming(maxR, { duration: RIPPLE_MS });
    ro.value = withTiming(0, { duration: RIPPLE_MS });
  };

  return (
    <APressable
      accessibilityRole="button"
      {...rest}
      accessibilityState={accessibilityState}
      aria-checked={accessibilityState?.checked}
      aria-selected={accessibilityState?.selected}
      aria-expanded={accessibilityState?.expanded}
      onLayout={(e: LayoutChangeEvent) => { size.current = { w: e.nativeEvent.layout.width, h: e.nativeEvent.layout.height }; rest.onLayout?.(e); }}
      onPressIn={(e) => { squash(true); spread(e.nativeEvent.locationX ?? 0, e.nativeEvent.locationY ?? 0); rest.onPressIn?.(e); }}
      onPressOut={(e) => { squash(false); rest.onPressOut?.(e); }}
      onPress={(e) => { if (haptic) tap(haptic); onPress?.(e); }}
      style={[a, style]}
    >
      {children}
      {highlight ? <Animated.View pointerEvents="none" style={[StyleSheet.absoluteFill, { borderRadius, backgroundColor: color.ink }, hl]} /> : null}
      {reduced ? null : (
        <Animated.View pointerEvents="none" style={[StyleSheet.absoluteFill, { borderRadius, overflow: "hidden" }]}>
          <Animated.View style={[{ position: "absolute", backgroundColor: color.ink }, ripple]} />
        </Animated.View>
      )}
    </APressable>
  );
}
