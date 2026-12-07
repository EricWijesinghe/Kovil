import { BlurView } from "expo-blur";
import { LinearGradient } from "expo-linear-gradient";
import { useEffect } from "react";
import { Platform, StyleSheet, useWindowDimensions, View } from "react-native";
import Animated, {
  Easing, useAnimatedStyle, useReducedMotion, useSharedValue, withRepeat, withTiming,
} from "react-native-reanimated";
import { color } from "./tokens";

const DRIFT_MS = 14000;
// Web: blur each blob once (GPU-cached layer) instead of a full-screen backdrop-filter re-sampling animated content.
const WEB = Platform.OS === "web";
const WEB_SOFT = WEB ? ({ filter: "blur(90px)" } as object) : null;

function Blob({ c, x, y, size, phase }: { c: string; x: number; y: number; size: number; phase: number }) {
  const t = useSharedValue(0);
  const still = useReducedMotion();
  useEffect(() => {
    if (!still) t.set(withRepeat(withTiming(1, { duration: DRIFT_MS + phase * 2000, easing: Easing.inOut(Easing.sin) }), -1, true));
  }, [still, phase, t]);
  const s = useAnimatedStyle(() => ({
    transform: [
      { translateX: (t.value - 0.5) * size * 0.5 * (phase % 2 ? 1 : -1) },
      { translateY: (t.value - 0.5) * size * 0.35 },
      { scale: 1 + t.value * 0.15 },
    ],
  }));
  return (
    <Animated.View
      pointerEvents="none"
      style={[{ position: "absolute", left: x - size / 2, top: y - size / 2, width: size, height: size, borderRadius: size / 2, backgroundColor: c, opacity: 0.55 }, WEB_SOFT, s]}
    />
  );
}

/** Living background: deep gradient + slow drifting colour fields, softened by one full-screen blur. */
export function Aurora() {
  const { width: w, height: h } = useWindowDimensions();
  const big = Math.max(w, h) * 0.6;
  return (
    // Blobs are larger than the screen by design: clip them so they never widen the page (web scrollWidth, RTL shift).
    <View style={[StyleSheet.absoluteFill, styles.clip]} pointerEvents="none">
      <LinearGradient colors={color.aurora} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={StyleSheet.absoluteFill} />
      <Blob c={color.blobs[0]} x={w * 0.15} y={h * 0.12} size={big} phase={0} />
      <Blob c={color.blobs[1]} x={w * 0.95} y={h * 0.35} size={big * 0.9} phase={1} />
      <Blob c={color.blobs[2]} x={w * 0.25} y={h * 0.85} size={big * 0.8} phase={2} />
      <Blob c={color.blobs[3]} x={w * 0.85} y={h * 0.95} size={big * 0.6} phase={3} />
      {WEB ? null : <BlurView intensity={90} tint="dark" style={StyleSheet.absoluteFill} blurMethod="dimezisBlurViewSdk31Plus" />}
    </View>
  );
}

const styles = StyleSheet.create({ clip: { overflow: "hidden" } });
