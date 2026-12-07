import { LinearGradient } from "expo-linear-gradient";
import { useEffect } from "react";
import { StyleSheet, View, type DimensionValue, type StyleProp, type ViewStyle } from "react-native";
import Animated, { Easing, useAnimatedStyle, useReducedMotion, useSharedValue, withRepeat, withTiming } from "react-native-reanimated";
import { radius as R } from "./tokens";

const SHIMMER_MS = 1400;

/** Loading placeholder with a slow highlight sweep. Reduced motion holds a still grey block. */
export function Skeleton({ width = "100%", height = 16, borderRadius = R.sm, style }: {
  width?: DimensionValue; height?: number; borderRadius?: number; style?: StyleProp<ViewStyle>;
}) {
  const reduced = useReducedMotion();
  const t = useSharedValue(0);
  useEffect(() => {
    if (!reduced) t.set(withRepeat(withTiming(1, { duration: SHIMMER_MS, easing: Easing.inOut(Easing.ease) }), -1, false));
  }, [reduced, t]);
  const sweep = useAnimatedStyle(() => ({ transform: [{ translateX: (t.value * 2 - 1) * 200 }] }));
  return (
    <View style={[{ width, height, borderRadius, overflow: "hidden", backgroundColor: "#E8E8ED" }, style]} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      {reduced ? null : (
        <Animated.View style={[StyleSheet.absoluteFill, sweep]} pointerEvents="none">
          <LinearGradient colors={["rgba(255,255,255,0)", "rgba(255,255,255,0.85)", "rgba(255,255,255,0)"]} start={{ x: 0, y: 0.5 }} end={{ x: 1, y: 0.5 }} style={StyleSheet.absoluteFill} />
        </Animated.View>
      )}
    </View>
  );
}
