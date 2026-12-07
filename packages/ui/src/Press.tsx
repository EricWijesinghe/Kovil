import * as Haptics from "expo-haptics";
import type { ReactNode } from "react";
import { Platform, Pressable, type PressableProps, type StyleProp, type ViewStyle } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSpring } from "react-native-reanimated";
import { pressScale, SPRING } from "./motion";

const APressable = Animated.createAnimatedComponent(Pressable);

export function tap(kind: "light" | "medium" | "success" = "light") {
  if (Platform.OS === "web") return;
  if (kind === "success") void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
  else void Haptics.impactAsync(kind === "medium" ? Haptics.ImpactFeedbackStyle.Medium : Haptics.ImpactFeedbackStyle.Light);
}

/** Pressable that sinks under the finger on the shared spring, plus a haptic tick. Reduced motion: no scale. */
export function Press({ children, style, onPress, haptic = "light", ...rest }: Omit<PressableProps, "style" | "children"> & {
  children: ReactNode; style?: StyleProp<ViewStyle>; haptic?: "light" | "medium" | "success" | false;
}) {
  const reduced = useReducedMotion();
  const s = useSharedValue(1);
  const a = useAnimatedStyle(() => ({ transform: [{ scale: s.value }] }));
  const sink = (pressed: boolean) => { s.value = withSpring(pressScale(pressed, reduced), SPRING); };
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
    </APressable>
  );
}
