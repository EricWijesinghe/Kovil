import { useEffect, useState } from "react";
import { AccessibilityInfo, Platform } from "react-native";

const WEB_QUERY = "(prefers-reduced-transparency: reduce)";

/** "Reduce Transparency" (iOS setting, or the browser media query on web): glass falls back to solid surfaces. */
export function useReduceTransparency(): boolean {
  const [on, setOn] = useState(false);
  useEffect(() => {
    if (Platform.OS === "web") {
      // react-native-web has no isReduceTransparencyEnabled; browsers expose a media query instead.
      const mq = globalThis.matchMedia?.(WEB_QUERY);
      if (!mq) return;
      const update = () => setOn(mq.matches);
      update();
      mq.addEventListener("change", update);
      return () => mq.removeEventListener("change", update);
    }
    if (typeof AccessibilityInfo.isReduceTransparencyEnabled !== "function") return;
    AccessibilityInfo.isReduceTransparencyEnabled().then(setOn, () => setOn(false));
    const sub = AccessibilityInfo.addEventListener("reduceTransparencyChanged", setOn);
    return () => sub.remove();
  }, []);
  return on;
}
