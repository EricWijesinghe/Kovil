import { Platform, type TextStyle } from "react-native";
import { useAnimatedStyle, type SharedValue } from "react-native-reanimated";
import { largeTitleProgress, largeTitleSize } from "./motion";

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
