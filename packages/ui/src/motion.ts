/** One spring for everything that moves (ADR-030). Pure data so it can be unit-tested without React Native. */
export const SPRING = { damping: 18, stiffness: 180, mass: 0.9 } as const;

/** Press sink amount under the finger. */
export const PRESS_SCALE = 0.96;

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
