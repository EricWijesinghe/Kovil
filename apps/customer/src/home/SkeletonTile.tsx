import { color, Glass, radius, space } from "@kovil/ui";
import { useEffect } from "react";
import { StyleSheet, View } from "react-native";
import Animated, { cancelAnimation, Easing, useAnimatedStyle, useReducedMotion, useSharedValue, withRepeat, withTiming } from "react-native-reanimated";

const SHIMMER_MS = 900;
const BASE_OPACITY = 0.35;
const SHIMMER_RANGE = 0.35;
/** Tile body under the image, matches ProductTile's text block height. */
const BODY_HEIGHT = 80;

/** Loading placeholder with a looping shimmer. Reduced motion keeps it static. */
export function SkeletonTile({ width }: { width: number }) {
  const reduced = useReducedMotion();
  const phase = useSharedValue(0);
  useEffect(() => {
    if (reduced) return;
    phase.value = withRepeat(withTiming(1, { duration: SHIMMER_MS, easing: Easing.inOut(Easing.ease) }), -1, true);
    return () => cancelAnimation(phase);
  }, [reduced, phase]);
  const shine = useAnimatedStyle(() => ({ opacity: BASE_OPACITY + phase.value * SHIMMER_RANGE }));
  return (
    <Glass radius={radius.lg} style={{ width, height: width + BODY_HEIGHT }}>
      <Animated.View style={[StyleSheet.absoluteFill, { backgroundColor: color.glassStrong }, shine]} />
    </Glass>
  );
}

/** Wrapping row of placeholders for first load and next-page load. */
export function SkeletonGrid({ count, width }: { count: number; width: number }) {
  return (
    <View style={styles.row}>
      {Array.from({ length: count }, (_, i) => <SkeletonTile key={i} width={width} />)}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
});
