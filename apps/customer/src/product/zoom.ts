export const MIN_ZOOM = 1;
export const MAX_ZOOM = 4;
/** Below this the pinch snaps back to 1x on release, so a small pinch never leaves the image slightly enlarged. */
const SNAP_ZOOM = 1.05;

export interface TouchPoint { pageX: number; pageY: number }

export function touchDistance(a: TouchPoint, b: TouchPoint): number {
  return Math.hypot(a.pageX - b.pageX, a.pageY - b.pageY);
}

/** Scale relative to the scale at pinch start, clamped to the allowed zoom range. */
export function pinchScale(startScale: number, startDist: number, dist: number): number {
  if (startDist <= 0) return startScale;
  const next = (startScale * dist) / startDist;
  return Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, next));
}

export function settleZoom(scale: number): number {
  return scale < SNAP_ZOOM ? MIN_ZOOM : scale;
}
