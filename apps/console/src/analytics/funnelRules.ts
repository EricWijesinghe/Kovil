import type { FunnelStep } from "../api/analytics";

/** Step-to-step conversion (0..1), null when the previous step has no sessions. */
export const stepRate = (steps: FunnelStep[], index: number): number | null => {
  if (index <= 0 || index >= steps.length) return null;
  const prev = steps[index - 1].sessions;
  return prev === 0 ? null : steps[index].sessions / prev;
};

/** Bar heights scaled to the largest session count, so the widest bar fills the chart. */
export const barHeights = (steps: FunnelStep[], maxPx: number): number[] => {
  const max = Math.max(0, ...steps.map((s) => s.sessions));
  return steps.map((s) => (max === 0 ? 0 : Math.round((s.sessions / max) * maxPx)));
};

/** Percent label, e.g. 0.237 -> "23.7%"; null -> em dash. */
export const percentLabel = (rate: number | null): string =>
  rate === null ? "—" : `${(rate * 100).toFixed(1)}%`;
