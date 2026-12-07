import type { FraudAction, ReviewStatus } from "../api/fraud";

/** Only open items can be decided; the server returns 409 otherwise. */
export const canDecide = (status: ReviewStatus): boolean => status === "OPEN";

/** Risk bands mirror RiskRules thresholds (REVIEW at 50, BLOCK at 80). */
export const riskBand = (score: number): "low" | "medium" | "high" => {
  if (score >= 80) return "high";
  return score >= 50 ? "medium" : "low";
};

/** Yesterday in Seoul, the server default for the brief. */
export const defaultBriefDay = (now: Date = new Date()): string => {
  const seoul = new Date(now.getTime() + 9 * 60 * 60 * 1000 - 24 * 60 * 60 * 1000);
  return seoul.toISOString().slice(0, 10);
};

export const actionLabelKey = (action: FraudAction): string => `fraud.action.${action}`;
