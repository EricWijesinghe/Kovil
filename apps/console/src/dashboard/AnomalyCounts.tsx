import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { ANOMALY_SUMMARY_KEY, ANOMALY_TYPES } from "../screens/Orders";
import { Button, Failed, Loading } from "../ui/primitives";
import { t } from "../i18n/useT";

/** Dashboard card body (A-14): the open count per invoice anomaly category. Each count opens its list. */
export function AnomalyCounts() {
  const navigate = useNavigate();
  const q = useQuery({ queryKey: ANOMALY_SUMMARY_KEY, queryFn: () => api.anomalySummary() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  return (
    <div className="flex flex-col gap-2">
      <p className="text-sm text-dim">{t("ao.total", { count: q.data.total })}</p>
      <ul className="grid grid-cols-2 gap-2">
        {ANOMALY_TYPES.map((type) => (
          <li key={type}>
            <Button variant="ghost" className="w-full justify-between" onClick={() => void navigate({ to: "/orders", search: { tab: type } })}>
              <span>{t(`ao.tab.${type}`)}</span>
              <span className="tabular-nums">{q.data.counts[type]}</span>
            </Button>
          </li>
        ))}
      </ul>
    </div>
  );
}
