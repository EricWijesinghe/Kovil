import { useEffect, useState } from "react";
import { AccessibilityInfo, Platform } from "react-native";
import { watchMediaQuery } from "./mediaQuery";

const WEB_QUERY = "(prefers-reduced-transparency: reduce)";

/** "Reduce Transparency" (iOS setting, or the browser media query on web): glass falls back to solid surfaces. */
export function useReduceTransparency(): boolean {
  const [on, setOn] = useState(false);
  useEffect(() => {
    if (Platform.OS === "web") {
      // react-native-web has no isReduceTransparencyEnabled; browsers expose a media query instead.
      return watchMediaQuery(globalThis.matchMedia?.(WEB_QUERY), setOn);
    }
    if (typeof AccessibilityInfo.isReduceTransparencyEnabled !== "function") return;
    AccessibilityInfo.isReduceTransparencyEnabled().then(setOn, () => setOn(false));
    const sub = AccessibilityInfo.addEventListener("reduceTransparencyChanged", setOn);
    return () => sub.remove();
  }, []);
  return on;
}
