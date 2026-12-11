import { useQuery } from "@tanstack/react-query";
import { Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { BENEFITS_QUERY_KEY, fetchBenefitsSummary } from "./api";
import { formatKrw } from "./summary";

/** Admin home tile: translation cost this month. Hidden when the caller cannot read the summary. */
export function TranslationCostTile() {
  const q = useQuery({ queryKey: BENEFITS_QUERY_KEY, queryFn: fetchBenefitsSummary, retry: false });
  if (!q.data) return null;
  return (
    <Panel className="flex flex-col gap-4 p-5">
      <p className="min-h-10 text-balance text-sm font-medium text-dim">{t("dash.translationCost")}</p>
      <p className="text-4xl font-semibold tabular-nums tracking-tight">{formatKrw(q.data.translationCostKrw)}</p>
    </Panel>
  );
}
