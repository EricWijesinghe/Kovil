import { DURATION, motionDuration } from "@kovil/ui/src/motion";

/** Fade for seller detail and sheet transitions. Reduced motion collapses it to an instant change. */
export function sellerFadeMs(reduced: boolean): number {
  return motionDuration(reduced, DURATION.base);
}

/** Bottom padding of a seller action bar: its own padding plus the device safe-area inset (home indicator). */
export function actionBarPaddingBottom(base: number, safeBottom: number): number {
  if (!(base >= 0) || !(safeBottom >= 0)) throw new RangeError(`action bar padding must be >= 0, got base ${base}, inset ${safeBottom}`);
  return base + safeBottom;
}
