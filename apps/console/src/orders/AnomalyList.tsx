import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { TrackingAnomalyItem, TrackingAnomalyType } from "../api/types";
import { t } from "../i18n/useT";
import { hoursSinceDelay } from "../chat/chatEscalationRules";
import { Badge, EmptyState, Failed, Loading, Panel } from "../ui/primitives";

/** A-14 invoice monitor rows with elapsed hours since the anomaly started and a seller phone route. */
export function AnomalyList({ type }: { type: TrackingAnomalyType }) {
  const q = useQuery({ queryKey: ["order-anomalies", type], queryFn: () => api.anomalies(type) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (q.data.length === 0) return <EmptyState label={t("ao.anomalyEmpty")} />;
  const nowMs = q.dataUpdatedAt;
  return (
    <div className="flex flex-col gap-3">
      {q.data.map((row: TrackingAnomalyItem) => (
        <Panel key={`${row.sellerOrderId}-${row.type}`} className="flex flex-wrap items-center justify-between gap-2">
          <span>
            <span className="font-medium tabular-nums">{row.orderNo}</span>{" "}
            <span className="text-sm text-dim">{t(`ao.type.${row.type}`)}</span>
            <span className="block text-sm text-dim">
              {t("ao.trackingNo")}: {row.trackingNo ?? t("ao.none")} · {t("ao.sellerId")}: {row.sellerId}
            </span>
          </span>
          <span className="flex flex-wrap items-center gap-3">
            {row.since ? <span className="text-sm tabular-nums text-dim">{t("ao.elapsed", { hours: hoursSinceDelay(row.since, nowMs) })}</span> : null}
            <Badge label={t(`order.status.${row.status}`)} />
            {row.sellerPublicId ? (
              <Link to="/sellers/$id" params={{ id: row.sellerPublicId }} className="text-sm text-action-text">
                {t("ao.action.callSeller")}
              </Link>
            ) : null}
          </span>
        </Panel>
      ))}
    </div>
  );
}
