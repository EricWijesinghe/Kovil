/**
 * Spring presets and motion maths (ADR-030 rev.3). Pure data so it can be unit-tested without React Native.
 * Presets are tuned to Apple's response/damping-ratio feel: response = 2π/ω, ζ = c / (2√(k·m)).
 */
export const SPRING_PRESETS = {
  /** Press sink, toggles, small state changes: response ~0.35 s, ζ 0.9, no overshoot. */
  snappy: { damping: 32, stiffness: 322, mass: 1 },
  /** Default for sheets, cards and most transitions: response ~0.45 s, ζ 0.85. */
  smooth: { damping: 24, stiffness: 195, mass: 1 },
  /** Large surfaces and hero moves: response ~0.5 s, ζ 0.9. */
  gentle: { damping: 23, stiffness: 158, mass: 1 },
  /** Celebratory moments only (add to bag, success): a small overshoot. */
  bouncy: { damping: 11, stiffness: 200, mass: 0.8 },
} as const;

export type SpringPreset = keyof typeof SPRING_PRESETS;

/** Back-compat alias: existing callers use the smooth preset. */
export const SPRING = SPRING_PRESETS.smooth;

/** Press sink amount under the finger (owner brief: 0.97). */
export const PRESS_SCALE = 0.97;

/** Pressed-state highlight overlay opacity. The overlay is ink, so it darkens white surfaces. */
export const HIGHLIGHT_OPACITY = 0.08;

/** Sheet, tab and fade durations (ms) used when motion is allowed; reduced motion uses 0. */
export const DURATION = { fast: 150, base: 260 } as const;

/** Per-item delay for staggered list entrances, and the item count after which the rest enter together. */
export const STAGGER_MS = 40;
export const STAGGER_CAP = 8;

/** Scroll distance (px) over which a large title collapses into the navigation bar. */
export const LARGE_TITLE_DISTANCE = 44;

/** Large-title font sizes at rest and fully collapsed (tokens: font.display, font.title). */
export const LARGE_TITLE_SIZE = { from: 34, to: 17 } as const;

/** Sheet dismissal: drag past this fraction of its height, or flick faster than this (px/ms). */
export const DISMISS_FRACTION = 0.35;
export const DISMISS_VELOCITY = 0.6;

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

/** Delay (ms) for item `index` of a staggered entrance. Reduced motion enters everything at once. */
export function staggerDelay(index: number, reduced: boolean): number {
  if (!Number.isInteger(index) || index < 0) throw new RangeError(`stagger index must be a non-negative integer, got ${index}`);
  return reduced ? 0 : Math.min(index, STAGGER_CAP) * STAGGER_MS;
}

/** 0 at rest, 1 once the list has scrolled `LARGE_TITLE_DISTANCE` px. Drives the large-title collapse. */
export function largeTitleProgress(offsetY: number, distance: number = LARGE_TITLE_DISTANCE): number {
  if (!(distance > 0)) throw new RangeError(`collapse distance must be positive, got ${distance}`);
  return Math.min(1, Math.max(0, offsetY / distance));
}

/** Title font size at a collapse progress (0..1), interpolated linearly from the large to the compact size. */
export function largeTitleSize(progress: number): number {
  const p = Math.min(1, Math.max(0, progress));
  return LARGE_TITLE_SIZE.from + (LARGE_TITLE_SIZE.to - LARGE_TITLE_SIZE.from) * p;
}

/** Sheet drag: only downward travel moves the sheet; upward drags rest at 0 (no rubber band past the rest point). */
export function sheetDragOffset(dy: number): number {
  return Math.max(0, dy);
}

/** Dismiss when dragged past `DISMISS_FRACTION` of the sheet height or flicked down faster than `DISMISS_VELOCITY`. */
export function shouldDismissSheet(dy: number, vy: number, height: number): boolean {
  return height > 0 && (dy > height * DISMISS_FRACTION || vy > DISMISS_VELOCITY);
}

/** Jelly press squash (rev.4): wider and shorter under the finger. Reduced motion stays still (colour only). */
export const JELLY_SQUASH = { x: 1.02, y: 0.96 } as const;

export function jellyScale(pressed: boolean, reduced: boolean): { x: number; y: number } {
  return pressed && !reduced ? { x: JELLY_SQUASH.x, y: JELLY_SQUASH.y } : { x: 1, y: 1 };
}

/** Ripple from the touch point: duration and the easing curve (ease-out cubic). */
export const RIPPLE_MS = 480;

/** Ripple radius at `progress` (0..1, clamped) out to `maxRadius`. */
export function rippleRadius(progress: number, maxRadius: number): number {
  if (!(maxRadius >= 0)) throw new RangeError(`ripple max radius must be >= 0, got ${maxRadius}`);
  const p = Math.min(1, Math.max(0, progress));
  return maxRadius * (1 - (1 - p) ** 3);
}

/** Add-to-cart bump: the button swells this much, then a bouncy spring settles it back to 1 (celebratory, once). */
export const ADD_BUMP_SCALE = 1.06;

/** Scale for the add button while the bump plays. Reduced motion stays still; the filled state carries the feedback. */
export function addBumpScale(bumping: boolean, reduced: boolean): number {
  return bumping && !reduced ? ADD_BUMP_SCALE : 1;
}

/** Distance from a touch point (x, y) to the farthest corner of a w x h box: the ripple must cover it. */
export function rippleMaxRadius(x: number, y: number, w: number, h: number): number {
  return Math.hypot(Math.max(x, w - x), Math.max(y, h - y));
}

/** Liquid fill level (0..1) with a sine wobble; `t` is in cycles, so the surface never jumps. */
export function liquidLevel(fill: number, t: number, amplitude: number = 0.04): number {
  const base = Math.min(1, Math.max(0, fill));
  return Math.min(1, Math.max(0, base + amplitude * Math.sin(2 * Math.PI * t)));
}

/** X offset of a shimmer band that sweeps from -width to +width across a box as progress goes 0 -> 1. */
export function shimmerOffset(progress: number, width: number): number {
  if (!(width > 0)) throw new RangeError(`shimmer width must be positive, got ${width}`);
  return -width + 2 * width * Math.min(1, Math.max(0, progress));
}

/** Slow drift for the aurora blobs: periods stay in the 20-40 s band so motion reads as watery, not busy. */
export const AQUA_PERIOD_S = { min: 20, max: 40 } as const;

export function aquaPeriodS(index: number): number {
  if (!Number.isInteger(index) || index < 0) throw new RangeError(`aqua index must be a non-negative integer, got ${index}`);
  return AQUA_PERIOD_S.min + ((index * 7) % 5) * 5;
}

/** Offset (px) of a blob at time `t` seconds: a sine of amplitude `amplitude` over `periodS`. Reduced motion holds still. */
export function aquaDrift(t: number, periodS: number, amplitude: number, reduced: boolean = false, phase: number = 0): number {
  if (!(periodS > 0)) throw new RangeError(`aqua period must be positive, got ${periodS}`);
  return reduced ? 0 : amplitude * Math.sin(2 * Math.PI * (t / periodS) + phase);
}

export type StackAnimation = "slide_from_right" | "slide_from_bottom" | "fade";

/**
 * Native stack push/modal animation. Native stacks take no custom spring curve, so the platform's spring-like
 * slide is used; reduced motion swaps it for a fade.
 */
export function stackAnimation(kind: "push" | "modal", reduced: boolean): StackAnimation {
  if (reduced) return "fade";
  return kind === "modal" ? "slide_from_bottom" : "slide_from_right";
}
