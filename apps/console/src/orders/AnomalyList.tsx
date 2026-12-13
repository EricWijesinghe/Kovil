import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { TrackingAnomalyItem, TrackingAnomalyType } from "../api/types";
import { t } from "../i18n/useT";
import { formatDateTime } from "../i18n/format";
import { hoursSinceDelay } from "../chat/chatEscalationRules";
import { EmptyState, Failed, Loading } from "../ui/primitives";
import { DASH, SM_OUTLINE, isOverDeadline } from "./orderDrawerRules";

/** A-14 invoice monitor table. Entry time is the shipped instant; a missing-entry row has none, so 입력 shows "—". */
export function AnomalyList({ type }: { type: TrackingAnomalyType }) {
  const q = useQuery({ queryKey: ["order-anomalies", type], queryFn: () => api.anomalies(type) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (q.data.length === 0) return <EmptyState label={t("ao.anomalyEmpty")} />;
  const nowMs = q.dataUpdatedAt;
  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[640px] border-collapse text-sm">
        <thead>
          <tr className="border-b border-hairline text-left text-dim">
            <th className="py-2 pr-3 font-medium">{t("ao.orderNo")}</th>
            <th className="py-2 pr-3 font-medium">{t("ao.col.seller")}</th>
            <th className="py-2 pr-3 font-medium">{t("ao.trackingNo")}</th>
            <th className="py-2 pr-3 font-medium">{t("ao.col.enteredAt")}</th>
            <th className="py-2 pr-3 font-medium">{t("ao.col.elapsed")}</th>
            <th className="py-2 font-medium">{t("ao.col.action")}</th>
          </tr>
        </thead>
        <tbody>
          {q.data.map((row) => (
            <AnomalyRow key={`${row.sellerOrderId}-${row.type}`} row={row} type={type} nowMs={nowMs} />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function AnomalyRow({ row, type, nowMs }: { row: TrackingAnomalyItem; type: TrackingAnomalyType; nowMs: number }) {
  const hours = row.since ? hoursSinceDelay(row.since, nowMs) : null;
  const enteredAt = type === "MISSING_ENTRY" || !row.since ? DASH : formatDateTime(row.since);
  return (
    <tr className="border-b border-hairline align-middle">
      <td className="py-3 pr-3 tabular-nums">{row.orderNo}</td>
      <td className="py-3 pr-3">{row.shopName ?? `#${row.sellerId}`}</td>
      <td className="py-3 pr-3 tabular-nums">{waybillLabel(row.carrierCode, row.trackingNo) ?? DASH}</td>
      <td className="py-3 pr-3 tabular-nums">{enteredAt}</td>
      <td className="py-3 pr-3 tabular-nums">
        {hours === null ? DASH : <span className={isOverDeadline(hours) ? "font-semibold text-[#b54708]" : ""}>{t("ao.hours", { hours })}</span>}
      </td>
      <td className="py-3">
        {row.sellerPublicId ? (
          <Link to="/sellers/$id" params={{ id: row.sellerPublicId }} className={SM_OUTLINE}>
            {t("ao.action.callSeller")}
          </Link>
        ) : (
          DASH
        )}
      </td>
    </tr>
  );
}

/** Prototype 송장 cell "한진 512003318842": carrier name, then the waybill. */
function waybillLabel(carrier: string | null | undefined, trackingNo: string | null): string | null {
  if (!trackingNo) return null;
  return carrier ? `${t(`ao.carrier.${carrier}`)} ${trackingNo}` : trackingNo;
}
