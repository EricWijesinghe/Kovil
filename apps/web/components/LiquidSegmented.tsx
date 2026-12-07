"use client";

import { useEffect, useRef, useState, type CSSProperties, type KeyboardEvent, type PointerEvent } from "react";

export interface SegmentOption<T extends string> {
  readonly value: T;
  readonly label: string;
}

interface Props<T extends string> {
  readonly options: readonly SegmentOption<T>[];
  readonly value: T;
  readonly onChange: (value: T) => void;
  readonly ariaLabel: string;
}

/** Fraction of the track a release must travel before the capsule commits to the next segment. */
const COMMIT_FRACTION = 0.5;
/** Seconds of fling velocity (px/ms) projected forward on release. */
const PROJECTION_MS = 180;

/** Index whose segment the release lands on, using the fling-projected position (pure, testable). */
export function releaseIndex(offsetPx: number, velocityPxMs: number, segmentPx: number, count: number): number {
  if (segmentPx <= 0 || count <= 0) return 0;
  const projected = offsetPx + velocityPxMs * PROJECTION_MS;
  const raw = Math.round(projected / segmentPx);
  return Math.min(Math.max(raw, 0), count - 1);
}

/** Capsule motion: a spring slide, or under reduced motion an instant move with a 120 ms opacity fade. */
export function capsuleMotion(reduced: boolean): { transition: string; className: string } {
  if (reduced) return { transition: "none", className: "liquid-segmented__capsule liquid-segmented__capsule--fade" };
  return { transition: "transform 420ms cubic-bezier(0.34, 1.4, 0.64, 1)", className: "liquid-segmented__capsule" };
}

const REDUCED_QUERY = "(prefers-reduced-motion: reduce)";

function usePrefersReducedMotion(): boolean {
  const [reduced, setReduced] = useState(false);
  useEffect(() => {
    const mq = window.matchMedia(REDUCED_QUERY);
    const update = () => setReduced(mq.matches);
    update();
    mq.addEventListener("change", update);
    return () => mq.removeEventListener("change", update);
  }, []);
  return reduced;
}

/**
 * Segmented control with the same liquid capsule as the app tab bar: a raised clear capsule that slides on a
 * spring (CSS cubic-bezier, no View Transitions), follows a drag, and snaps by fling projection. Keyboard:
 * arrow keys move the selection.
 */
export function LiquidSegmented<T extends string>({ options, value, onChange, ariaLabel }: Props<T>) {
  const trackRef = useRef<HTMLDivElement | null>(null);
  const drag = useRef<{ startX: number; startOffset: number; lastX: number; lastT: number; velocity: number } | null>(null);
  const [dragOffset, setDragOffset] = useState<number | null>(null);
  const [trackWidth, setTrackWidth] = useState(0);
  const reduced = usePrefersReducedMotion();
  const count = options.length;
  const activeIndex = Math.max(0, options.findIndex((o) => o.value === value));
  const segmentPx = (trackWidth - 8) / Math.max(count, 1);

  useEffect(() => {
    const el = trackRef.current;
    if (!el) return;
    const update = () => setTrackWidth(el.clientWidth);
    update();
    const observer = new ResizeObserver(update);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);
  const restOffset = activeIndex * segmentPx;

  const onPointerDown = (e: PointerEvent<HTMLDivElement>) => {
    if (segmentPx <= 0) return;
    e.currentTarget.setPointerCapture(e.pointerId);
    drag.current = { startX: e.clientX, startOffset: restOffset, lastX: e.clientX, lastT: performance.now(), velocity: 0 };
    setDragOffset(restOffset);
  };

  const onPointerMove = (e: PointerEvent<HTMLDivElement>) => {
    const d = drag.current;
    if (!d) return;
    const now = performance.now();
    d.velocity = (e.clientX - d.lastX) / Math.max(now - d.lastT, 1);
    d.lastX = e.clientX;
    d.lastT = now;
    const max = (count - 1) * segmentPx;
    const raw = d.startOffset + (e.clientX - d.startX);
    // Rubber-band past the ends: the capsule trails the finger at a third of the distance.
    const clamped = raw < 0 ? raw / 3 : raw > max ? max + (raw - max) / 3 : raw;
    setDragOffset(clamped);
  };

  const onPointerUp = () => {
    const d = drag.current;
    drag.current = null;
    if (!d || dragOffset === null) {
      setDragOffset(null);
      return;
    }
    const next = releaseIndex(dragOffset, d.velocity, segmentPx, count);
    setDragOffset(null);
    const option = options[next];
    if (option && option.value !== value) onChange(option.value);
  };

  const onKeyDown = (e: KeyboardEvent<HTMLDivElement>) => {
    const dir = e.key === "ArrowRight" || e.key === "ArrowDown" ? 1 : e.key === "ArrowLeft" || e.key === "ArrowUp" ? -1 : 0;
    if (dir === 0) return;
    e.preventDefault();
    const option = options[Math.min(Math.max(activeIndex + dir, 0), count - 1)];
    if (option && option.value !== value) onChange(option.value);
  };

  const offset = dragOffset ?? restOffset;
  const motion = capsuleMotion(reduced);
  const capsule: CSSProperties = {
    width: segmentPx,
    transform: `translateX(${offset}px)`,
    transition: dragOffset === null ? motion.transition : "none",
  };

  return (
    <div
      ref={trackRef}
      role="radiogroup"
      aria-label={ariaLabel}
      tabIndex={0}
      onKeyDown={onKeyDown}
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={onPointerUp}
      onPointerCancel={onPointerUp}
      className="liquid-segmented"
      style={{ position: "relative", display: "flex", height: 48, padding: 4, borderRadius: 24, background: "#E9ECF2", touchAction: "pan-y", userSelect: "none" }}
    >
      {segmentPx > 0 ? (
        <span key={reduced ? activeIndex : "capsule"} aria-hidden="true" className={motion.className} style={{ ...capsule, position: "absolute", top: -6, bottom: -6, left: 4, borderRadius: 999, background: "rgba(255,255,255,0.42)", border: "1.5px solid rgba(255,255,255,0.95)", boxShadow: "0 6px 14px rgba(31,95,191,0.22)", pointerEvents: "none" }} />
      ) : null}
      {options.map((o, i) => {
        const on = i === activeIndex;
        return (
          <button
            key={o.value}
            type="button"
            role="radio"
            aria-checked={on}
            tabIndex={-1}
            onClick={() => onChange(o.value)}
            style={{ flex: 1, position: "relative", border: 0, background: "transparent", minHeight: 40, fontSize: 14, fontWeight: 600, color: on ? "#1F5FBF" : "#515157", textShadow: on ? "none" : "0 1px 0 rgba(255,255,255,0.8)", cursor: "pointer", transform: on ? "translateY(-1px)" : "none", transition: "color 200ms ease, transform 300ms ease" }}
          >
            {o.label}
          </button>
        );
      })}
    </div>
  );
}
