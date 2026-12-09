import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { anomalyBreakdown } from "../ops/anomalyRules";
import { Failed, Loading } from "../ui/primitives";
import { t } from "../i18n/useT";

/** Invoice exception count with the missing / uncollected / other split (prototype a-dash). */
export function AnomalySummary() {
  const q = useQuery({ queryKey: ["order-anomaly-counts"], queryFn: () => api.anomalyCounts() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const b = anomalyBreakdown(q.data);
  return (
    <div className="flex flex-col gap-1">
      <p className="text-4xl font-semibold tabular-nums tracking-tight">{b.total.toLocaleString()}</p>
      <p className="text-sm text-dim">
        {t("dash.anomaly.breakdown", { missing: b.missing, uncollected: b.uncollected, other: b.other })}
      </p>
    </div>
  );
}
