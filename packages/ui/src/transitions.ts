import { FadeIn, FadeOut, SharedTransition, SlideInDown, SlideOutDown, type ILayoutAnimationBuilder } from "react-native-reanimated";
import { DURATION, SPRING_PRESETS, transitionFor } from "./motion";

/** Sheet enters on a smooth spring (physics, slight settle); reduced motion fades in. */
export function sheetEntering(reduced: boolean): ILayoutAnimationBuilder {
  const t = transitionFor("smooth", reduced);
  if (t.kind === "fade") return FadeIn.duration(t.ms);
  const p = SPRING_PRESETS[t.preset];
  return SlideInDown.springify().damping(p.damping).stiffness(p.stiffness).mass(p.mass);
}

/** Sheet exits on a fast timed slide; reduced motion fades out. */
export function sheetExiting(reduced: boolean): ILayoutAnimationBuilder {
  const t = transitionFor("snappy", reduced);
  return t.kind === "fade" ? FadeOut.duration(t.ms) : SlideOutDown.duration(DURATION.fast);
}

/**
 * Card -> detail. Put `sharedTransitionTag` on the card and the detail's hero, pass `sharedTransitionStyle`,
 * and use `entering`/`exiting` on the detail screen. Reduced motion: geometry snaps (duration 0) and the
 * screen fades, so nothing travels.
 */
export function cardToDetail(reduced: boolean): {
  sharedTransitionStyle: SharedTransition;
  entering: ILayoutAnimationBuilder;
  exiting: ILayoutAnimationBuilder;
} {
  const t = transitionFor("smooth", reduced);
  if (t.kind === "fade") {
    return { sharedTransitionStyle: SharedTransition.duration(0), entering: FadeIn.duration(t.ms), exiting: FadeOut.duration(t.ms) };
  }
  const p = SPRING_PRESETS[t.preset];
  return {
    sharedTransitionStyle: SharedTransition.springify().damping(p.damping).stiffness(p.stiffness).mass(p.mass),
    entering: FadeIn.duration(DURATION.base),
    exiting: FadeOut.duration(DURATION.fast),
  };
}
