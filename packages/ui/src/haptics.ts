import * as Haptics from "expo-haptics";
import { Platform } from "react-native";

export type HapticKind = "light" | "medium" | "success";

/** Fires a haptic tick. Web has no haptic engine, so it is a no-op there. */
export function tap(kind: HapticKind = "light"): void {
  if (Platform.OS === "web") return;
  if (kind === "success") void Haptics.notificationAsync(Haptics.NotificationFeedbackType.Success);
  else void Haptics.impactAsync(kind === "medium" ? Haptics.ImpactFeedbackStyle.Medium : Haptics.ImpactFeedbackStyle.Light);
}

/** Stable haptic trigger for components. `useHaptics().tap("success")`. Safe to call on web (no-op). */
export function useHaptics(): { tap: (kind?: HapticKind) => void } {
  return { tap };
}
