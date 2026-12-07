/** Pure drag maths for LiquidTabBar. Marked as worklets so they run on the UI thread during a pan. */

/** Index clamped to the valid tab range. */
export function clampIndex(i: number, count: number): number {
  "worklet";
  return Math.min(Math.max(i, 0), Math.max(count - 1, 0));
}

/** Overscroll past an end: distance grows, but the pull stiffens and never exceeds the dimension. */
export function rubberBand(distance: number, dimension: number): number {
  "worklet";
  const dim = Math.max(dimension, 1);
  return dim * (1 - 1 / ((Math.max(distance, 0) * 0.55) / dim + 1));
}

/** Tab the capsule should land on: the release position plus a short projection of the fling velocity. */
export function snapIndex(x: number, velocity: number, tabW: number, projectionS: number, count: number): number {
  "worklet";
  if (tabW <= 0) return 0;
  return clampIndex(Math.round((x + velocity * projectionS) / tabW), count);
}
