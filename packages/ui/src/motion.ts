/** Spring presets for everything that moves (ADR-030). Pure data so it can be unit-tested without React Native. */
export const SPRING_PRESETS = {
  /** Press sink, toggles, small state changes: quick, no overshoot. */
  snappy: { damping: 22, stiffness: 320, mass: 0.7 },
  /** Default for sheets, cards and most transitions. */
  smooth: { damping: 18, stiffness: 180, mass: 0.9 },
  /** Celebratory moments only (add to bag, success): a small overshoot. */
  bouncy: { damping: 11, stiffness: 200, mass: 0.8 },
} as const;

export type SpringPreset = keyof typeof SPRING_PRESETS;

/** Back-compat alias: existing callers use the smooth preset. */
export const SPRING = SPRING_PRESETS.smooth;

/** Press sink amount under the finger. */
export const PRESS_SCALE = 0.96;

/** Pressed-state highlight overlay opacity (white on dark glass). */
export const HIGHLIGHT_OPACITY = 0.12;

/** Sheet, tab and fade durations (ms) used when motion is allowed; reduced motion uses 0. */
export const DURATION = { fast: 150, base: 260 } as const;

/**
 * Motion is informational, never decorative (02-requirements 6A). When the user asks for reduced
 * motion, every animation collapses to an instant state change.
 */
export function motionDuration(reduced: boolean, ms: number): number {
  return reduced ? 0 : ms;
}

/** Scale target for a pressed state; reduced motion keeps the control still (colour/opacity feedback only). */
export function pressScale(pressed: boolean, reduced: boolean): number {
  return pressed && !reduced ? PRESS_SCALE : 1;
}

export type Transition =
  | { kind: "spring"; preset: SpringPreset }
  | { kind: "fade"; ms: number };

/**
 * Reduced motion swaps every spring or slide for a short fade (never a jump, never a bounce).
 * Callers map `spring` to Reanimated springs and `fade` to a timing or Fade layout animation.
 */
export function transitionFor(preset: SpringPreset, reduced: boolean): Transition {
  return reduced ? { kind: "fade", ms: DURATION.fast } : { kind: "spring", preset };
}

/** Pressed highlight opacity. Kept under reduced motion: it is colour feedback, not movement. */
export function highlightOpacity(pressed: boolean): number {
  return pressed ? HIGHLIGHT_OPACITY : 0;
}
