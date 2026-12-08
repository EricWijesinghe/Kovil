import type { RegDraft } from "./regDraft";
import type { RegStep } from "./registrationSteps";

export type AdvanceResult = { ok: true; next: number } | { ok: false; errors: string[] };

/** Keeps a wizard index inside the registry bounds. */
export const clampStep = (index: number, total: number): number => Math.min(Math.max(index, 0), total - 1);

/** Validates the current step; on success moves to the next index, clamped to the last step. */
export function advance(steps: readonly RegStep[], index: number, draft: RegDraft): AdvanceResult {
  const errors = steps[index]?.validate(draft) ?? [];
  if (errors.length > 0) return { ok: false, errors };
  return { ok: true, next: clampStep(index + 1, steps.length) };
}

/** Progress nav lets the seller jump back to any step, but never ahead of the current one. */
export const canJumpTo = (target: number, current: number, total: number): boolean =>
  target >= 0 && target < total && target <= current;

export const isLastStep = (index: number, total: number): boolean => index === total - 1;
