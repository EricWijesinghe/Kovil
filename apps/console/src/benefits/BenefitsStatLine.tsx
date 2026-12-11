import { t } from "../i18n/useT";
import type { BenefitsSummary } from "./api";
import { statValues } from "./summary";

/** One line: this month's coupon and points cost against commission revenue. */
export function BenefitsStatLine({ summary }: { summary: Partial<BenefitsSummary> }) {
  return <p className="mb-4 text-sm tabular-nums text-dim">{t("benefits.stat", statValues(summary))}</p>;
}
