/**
 * Pure fill maths for LiquidFill. No React Native imports, so it runs under vitest. Components feed these
 * values into Reanimated shared values (native) or CSS (web).
 */

export const FILL_MS = 520;
/** One full wave cycle, in ms. */
export const WAVE_PERIOD_MS = 1800;
/** Wave height as a fraction of the shape's size. */
export const WAVE_AMPLITUDE = 0.05;

const clamp01 = (n: number): number => (n < 0 ? 0 : n > 1 ? 1 : n);

/** Y of the liquid surface for a fill level: 0 is the bottom edge, 1 is the top. */
export function surfaceY(level: number, size: number): number {
  "worklet";
  if (!(size > 0)) throw new RangeError(`fill size must be positive, got ${size}`);
  return size * (1 - clamp01(level));
}

export interface WaveSpec {
  readonly width: number;
  readonly surfaceY: number;
  readonly bottomY: number;
  readonly amplitude: number;
  /** Wavelength in px. Defaults to width (one cycle across the path). */
  readonly period?: number;
  /** Horizontal shift in wave cycles; 1 is a full period. */
  readonly phase: number;
  readonly samples?: number;
}

/**
 * Closed SVG path: a sine surface across x = 0..width around surfaceY, then down to bottomY.
 * Clipped to the shape by the caller, so the surface may dip outside the box.
 */
export function wavePath({ width, surfaceY: y0, bottomY, amplitude, period = width, phase, samples = 24 }: WaveSpec): string {
  "worklet";
  if (!(width > 0)) throw new RangeError(`wave width must be positive, got ${width}`);
  if (!(period > 0)) throw new RangeError(`wave period must be positive, got ${period}`);
  const step = width / samples;
  let d = "";
  for (let i = 0; i <= samples; i++) {
    const x = i * step;
    const y = y0 + amplitude * Math.sin(2 * Math.PI * (x / period + phase));
    d += `${i === 0 ? "M" : "L"}${x.toFixed(2)} ${y.toFixed(2)}`;
  }
  return `${d}L${width} ${bottomY}L0 ${bottomY}Z`;
}
