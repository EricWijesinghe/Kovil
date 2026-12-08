import { DURATION, motionDuration } from "@kovil/ui";
import type { ReactNode } from "react";
import Animated, { FadeIn, useReducedMotion } from "react-native-reanimated";

/** Fades loaded content in over the base duration; reduced motion makes the swap instant. */
export function SellerFadeIn({ children }: { children: ReactNode }) {
  const reduced = useReducedMotion();
  return <Animated.View entering={FadeIn.duration(motionDuration(!!reduced, DURATION.base))}>{children}</Animated.View>;
}
