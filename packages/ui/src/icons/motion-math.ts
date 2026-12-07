/**
 * Pure motion math for the icon set. No React Native imports, so it runs under vitest. Components feed
 * these values into Reanimated shared values; reduced motion collapses every curve to its end state.
 */

export const clamp01 = (n: number): number => (n < 0 ? 0 : n > 1 ? 1 : n);

export const easeOutCubic = (t: number): number => 1 - (1 - clamp01(t)) ** 3;
export const easeInCubic = (t: number): number => clamp01(t) ** 3;

/** Reduced motion: an instant state change. Any progress above zero jumps straight to the end state. */
export function motionProgress(reduced: boolean, progress: number): number {
  return reduced ? (progress > 0 ? 1 : 0) : clamp01(progress);
}

/** Liquid fill level (0 empty .. 1 full) for the heart and bag. Rises with ease-out, so it settles like water. */
export function fillLevel(progress: number): number {
  return easeOutCubic(progress);
}

export interface Droplet {
  readonly x: number;
  readonly y: number;
  readonly opacity: number;
}

/** Droplet burst around a point: `count` drops fly outward from the touch origin and fade. */
export function burstDroplets(count: number, reach: number, progress: number, origin = { x: 0, y: 0 }): Droplet[] {
  const p = clamp01(progress);
  const dist = reach * easeOutCubic(p);
  const out: Droplet[] = [];
  for (let i = 0; i < count; i += 1) {
    const angle = (i * 2 * Math.PI) / count - Math.PI / 2;
    out.push({ x: origin.x + Math.cos(angle) * dist, y: origin.y + Math.sin(angle) * dist, opacity: 1 - p });
  }
  return out;
}

/** Ripple ("water drop") radius and opacity for a press ripple expanding from the touch point. */
export function rippleRing(progress: number, maxRadius: number): { radius: number; opacity: number } {
  const p = clamp01(progress);
  return { radius: maxRadius * easeOutCubic(p), opacity: 0.35 * (1 - p) };
}

/** Damped wobble in degrees for the bag add: decays to zero at both ends. */
export function wobbleDegrees(progress: number, amplitude = 8): number {
  const p = clamp01(progress);
  return amplitude * Math.sin(p * Math.PI * 3) * (1 - p);
}

export interface BlobEdges {
  readonly left: number;
  readonly right: number;
}

/**
 * Metaball tab indicator. The leading edge reaches the target first and the trailing edge lags, so the
 * blob stretches in the direction of travel. `velocity` (px per ms) adds a small extra stretch.
 * `halfWidth` is the indicator half width at rest; `from` and `to` are tab centres.
 */
export function blobEdges(from: number, to: number, halfWidth: number, progress: number, velocity = 0): BlobEdges {
  const p = clamp01(progress);
  const dir = to >= from ? 1 : -1;
  const front = from + (to - from) * easeOutCubic(p) + dir * halfWidth;
  const back = from + (to - from) * easeInCubic(p) - dir * halfWidth;
  const stretch = Math.min(Math.abs(velocity) * halfWidth * 0.6, halfWidth * 0.5);
  return { left: Math.min(front, back) - stretch, right: Math.max(front, back) + stretch };
}
