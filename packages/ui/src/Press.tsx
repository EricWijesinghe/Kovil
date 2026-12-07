import type { ReactNode } from "react";
import { Pressable, StyleSheet, type PressableProps, type StyleProp, type ViewStyle } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSpring, withTiming } from "react-native-reanimated";
import { tap, type HapticKind } from "./haptics";
import { DURATION, highlightOpacity, pressScale, SPRING_PRESETS, transitionFor } from "./motion";
import { color } from "./tokens";

export { tap } from "./haptics";

const APressable = Animated.createAnimatedComponent(Pressable);

/**
 * Pressable that sinks to 0.97 on the snappy spring, shows an ink highlight (darkens white surfaces), and fires
 * a haptic tick. Reduced motion: no scale, highlight fades only. `highlight={false}` for text-only links.
 */
export function Press({ children, style, onPress, haptic = "light", highlight = true, ...rest }: Omit<PressableProps, "style" | "children"> & {
  children: ReactNode; style?: StyleProp<ViewStyle>; haptic?: HapticKind | false; highlight?: boolean;
}) {
  const reduced = useReducedMotion();
  const s = useSharedValue(1);
  const h = useSharedValue(0);
  const a = useAnimatedStyle(() => ({ transform: [{ scale: s.value }] }));
  const hl = useAnimatedStyle(() => ({ opacity: h.value }));
  const borderRadius = StyleSheet.flatten(style)?.borderRadius ?? 0;
  const sink = (pressed: boolean) => {
    s.value = withSpring(pressScale(pressed, reduced), SPRING_PRESETS.snappy);
    const t = transitionFor("snappy", reduced);
    h.value = withTiming(highlightOpacity(pressed), { duration: t.kind === "fade" ? t.ms : DURATION.fast });
  };
  return (
    <APressable
      accessibilityRole="button"
      {...rest}
      onPressIn={(e) => { sink(true); rest.onPressIn?.(e); }}
      onPressOut={(e) => { sink(false); rest.onPressOut?.(e); }}
      onPress={(e) => { if (haptic) tap(haptic); onPress?.(e); }}
      style={[a, style]}
    >
      {children}
      {highlight ? <Animated.View pointerEvents="none" style={[StyleSheet.absoluteFill, { borderRadius, backgroundColor: color.ink }, hl]} /> : null}
    </APressable>
  );
}
