import { hasText } from "../trust/trustRules";
import { REVEAL_PURPOSES, type RevealPurpose } from "../api/userLookup";

/** A reveal needs a chosen purpose and a written reason (both are audited). */
export const canSubmitReveal = (purpose: RevealPurpose | null, reason: string): boolean =>
  purpose !== null && REVEAL_PURPOSES.includes(purpose) && hasText(reason);

/** Reads the free-text reason back out of a PII_REVEAL audit after-state. */
export const revealReasonOf = (after: Record<string, unknown> | null): string => {
  const reason = after?.reason;
  return typeof reason === "string" ? reason : "";
};

/** Member ids are UUIDs; the table shows the first block as the member number. */
export const memberNumber = (id: string): string => id.slice(0, 8);
