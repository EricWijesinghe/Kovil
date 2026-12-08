import { useEffect } from "react";
import { Platform, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { BlurView } from "expo-blur";
import Animated, { cancelAnimation, Easing, useAnimatedStyle, useReducedMotion, useSharedValue, withRepeat, withTiming } from "react-native-reanimated";
import { ensureWebStyle } from "./webDefs";
import { aquaPeriodS } from "./motion";
import { color } from "./tokens";

/** Four soft blobs (sky, periwinkle, mint, sun). Position and size are % / px; amp is the drift in px. */
const BLOBS = [
  { top: "-12%", left: "-12%", size: 560, amp: 46 },
  { top: "8%", left: "38%", size: 480, amp: 60 },
  { top: "44%", left: "70%", size: 420, amp: 38 },
  { top: "66%", left: "4%", size: 460, amp: 52 },
] as const;

const BLOB_ALPHA = 0.85;
/** Web drift keyframes, one per blob: the CSS twin of the native Reanimated sine. */
const DRIFT_CSS = BLOBS.map((b, i) => `@keyframes kovil-drift-${i} { 0%, 100% { transform: translate3d(0,0,0); } 50% { transform: translate3d(${b.amp}px, ${Math.round(b.amp * 0.6)}px, 0); } }`).join("\n");
const WEB_BLUR_PX = 60;
const NATIVE_BLUR = 70;

/**
 * Ambient watery backdrop (rev.4). Glass needs colourful, moving content behind it to read as glass; this
 * supplies it. Blobs drift on 20-40 s loops: CSS keyframes on web, Reanimated on native. Reduced motion: static.
 */
export function AquaBackdrop({ style }: { style?: StyleProp<ViewStyle> }) {
  const reduced = useReducedMotion();
  if (Platform.OS === "web") {
    ensureWebStyle("kovil-aqua-drift", DRIFT_CSS);
    return (
      <View pointerEvents="none" style={[styles.root, style]}>
        {BLOBS.map((b, i) => (
          <View key={i} style={[styles.blob, pos(b), {
            backgroundColor: color.blobs[i % color.blobs.length],
            filter: `blur(${WEB_BLUR_PX}px)`,
            ...(reduced ? {} : { animationName: `kovil-drift-${i}`, animationDuration: `${aquaPeriodS(i)}s`, animationIterationCount: "infinite", animationTimingFunction: "ease-in-out" }),
          } as ViewStyle]} />
        ))}
      </View>
    );
  }
  return (
    <View pointerEvents="none" style={[styles.root, style]}>
      {BLOBS.map((b, i) => <NativeBlob key={i} index={i} blob={b} reduced={!!reduced} />)}
      <BlurView intensity={NATIVE_BLUR} tint="light" style={StyleSheet.absoluteFill} pointerEvents="none" />
    </View>
  );
}

function NativeBlob({ index, blob, reduced }: { index: number; blob: (typeof BLOBS)[number]; reduced: boolean }) {
  const phase = useSharedValue(0);
  useEffect(() => {
    if (reduced) return;
    phase.value = withRepeat(withTiming(2 * Math.PI, { duration: aquaPeriodS(index) * 1000, easing: Easing.linear }), -1, false);
    return () => cancelAnimation(phase);
  }, [index, phase, reduced]);
  const drift = useAnimatedStyle(() => ({
    transform: [{ translateX: blob.amp * Math.sin(phase.value) }, { translateY: blob.amp * 0.6 * Math.cos(phase.value) }],
  }));
  return (
    <Animated.View style={[styles.blob, pos(blob), { backgroundColor: color.blobs[index % color.blobs.length], opacity: BLOB_ALPHA }, drift]} />
  );
}

const pos = (b: (typeof BLOBS)[number]) => ({ top: b.top, left: b.left, width: b.size, height: b.size, borderRadius: b.size / 2 }) as ViewStyle;

const styles = StyleSheet.create({
  root: { position: "absolute", start: 0, end: 0, top: 0, bottom: 0, overflow: "hidden", backgroundColor: color.light.bg },
  blob: { position: "absolute", opacity: BLOB_ALPHA },
});
