import type { ReactNode } from "react";
import { Platform, StyleSheet, type TextStyle } from "react-native";
import Animated, { useAnimatedScrollHandler, useAnimatedStyle, useReducedMotion, useSharedValue, type SharedValue } from "react-native-reanimated";
import { largeTitleProgress, largeTitleSize } from "./motion";
import { color } from "./tokens";

/**
 * Scroll-linked large-title collapse. Feed the list's scroll offset (a shared value updated by
 * useAnimatedScrollHandler) and spread the returned style onto the title Text: it shrinks from 34 to 17 px
 * over the first 44 px of scroll. Reduced motion: pass `reduced` to keep the title at rest.
 */
export function useLargeTitleStyle(scrollY: SharedValue<number>, reduced = false) {
  return useAnimatedStyle((): TextStyle => ({
    fontSize: reduced ? largeTitleSize(0) : largeTitleSize(largeTitleProgress(scrollY.value)),
    // Web: keep the title's line box from jumping as the size changes.
    ...(Platform.OS === "web" ? { lineHeight: largeTitleSize(largeTitleProgress(scrollY.value)) * 1.2 } : {}),
  }));
}

/** Shared scroll offset plus the handler to pass to Screen / DiscoveryList `onScroll`. */
export function useScrollOffset() {
  const scrollY = useSharedValue(0);
  const onScroll = useAnimatedScrollHandler((e) => { scrollY.value = e.contentOffset.y; });
  return { scrollY, onScroll };
}

/** Large page title (Apple-style): 34 px at rest, collapses to 17 px as the screen scrolls. */
export function LargeTitle({ scrollY, children }: { scrollY: SharedValue<number>; children: ReactNode }) {
  const reduced = useReducedMotion() ?? false;
  const size = useLargeTitleStyle(scrollY, reduced);
  return (
    <Animated.Text accessibilityRole="header" maxFontSizeMultiplier={1.6} style={[styles.title, size]}>
      {children}
    </Animated.Text>
  );
}

const styles = StyleSheet.create({
  title: { color: color.text, fontWeight: "700", letterSpacing: 0 },
});
