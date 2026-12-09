import { useState, type FormEvent } from "react";
import { useQuery } from "@tanstack/react-query";
import { useNavigate, useSearch } from "@tanstack/react-router";
import { api } from "../api/instance";
import type { OrderSearch } from "../api/admin";
import type { TrackingAnomalyItem, TrackingAnomalyType } from "../api/types";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Failed, Field, Loading, PageTitle, Panel, EmptyState, Muted } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";

export const ANOMALY_TYPES: TrackingAnomalyType[] = ["MISSING_ENTRY", "NOT_COLLECTED_48H", "DELIVERED_NO_COLLECTION", "DUPLICATE_TRACKING"];
type Tab = "all" | TrackingAnomalyType;
const TABS: Tab[] = ["all", ...ANOMALY_TYPES];
const HOUR_MS = 3_600_000;
/** Invoices entered this long ago without a carrier collection are shown as overdue. */
const OVERDUE_HOURS = 48;
export const ANOMALY_SUMMARY_KEY = ["order-anomaly-summary"];

const isAnomalyType = (value: string | undefined): value is TrackingAnomalyType =>
  ANOMALY_TYPES.includes(value as TrackingAnomalyType);

/** Staff orders (STAFF+): order search by number, tracking number or seller, and the invoice anomaly monitor. */
export function OrdersScreen() {
  return <Gate min="STAFF">{() => <OrdersView />}</Gate>;
}

function OrdersView() {
  const search = useSearch({ strict: false }) as { tab?: string };
  const [tab, setTab] = useState<Tab>(isAnomalyType(search.tab) ? search.tab : "all");
  const summary = useQuery({ queryKey: ANOMALY_SUMMARY_KEY, queryFn: () => api.anomalySummary() });
  const [draft, setDraft] = useState<OrderSearch>({});
  const [applied, setApplied] = useState<OrderSearch>({});

  const submit = (e: FormEvent) => {
    e.preventDefault();
    setApplied(draft);
  };

  return (
    <>
      <PageTitle>{t("o.orders")}</PageTitle>
      <div className="mb-4 flex flex-wrap gap-2" role="tablist">
        {TABS.map((k) => (
          <Button key={k} variant={tab === k ? "primary" : "ghost"} aria-selected={tab === k} onClick={() => setTab(k)}>
            {t(`ao.tab.${k}`)}
            {summary.data ? <span className="ms-2 tabular-nums">{k === "all" ? summary.data.total : summary.data.counts[k]}</span> : null}
          </Button>
        ))}
      </div>
      {tab === "all" ? (
        <>
          <form className="mb-4 grid gap-3 sm:grid-cols-4" onSubmit={submit}>
            <Field label={t("ao.orderNo")} value={draft.orderNo ?? ""} onChange={(e) => setDraft({ ...draft, orderNo: e.target.value })} />
            <Field label={t("ao.trackingNo")} value={draft.trackingNo ?? ""} onChange={(e) => setDraft({ ...draft, trackingNo: e.target.value })} />
            <Field label={t("ao.sellerId")} inputMode="numeric" value={draft.sellerId ?? ""} onChange={(e) => setDraft({ ...draft, sellerId: e.target.value })} />
            <div className="flex items-end">
              <Button type="submit">{t("ao.search")}</Button>
            </div>
          </form>
          <CursorList
            queryKey={["orders", applied]}
            fetchPage={(cursor) => api.orders(cursor, applied)}
            emptyLabel={t("o.queueEmpty")}
            renderItem={(o) => (
              <Panel className="flex flex-wrap items-center justify-between gap-2">
                <span>
                  <span className="font-medium tabular-nums">{o.orderNo}</span>{" "}
                  <span className="text-sm text-dim">{t("cn.orderPlaced")} {o.createdAt.slice(0, 10)}</span>
                  <span className="block text-sm text-dim">{t("order.sellerCount", { count: o.sellerCount })} · {o.buyerId.slice(0, 8)}</span>
                </span>
                <span className="flex items-center gap-3">
                  <span className="tabular-nums text-action-text">{formatKrw(o.totalKrw)}</span>
                  <Badge label={t(`order.status.${o.status}`)} />
                </span>
              </Panel>
            )}
          />
        </>
      ) : (
        <AnomalyList type={tab} />
      )}
    </>
  );
}

function AnomalyList({ type }: { type: TrackingAnomalyType }) {
  const navigate = useNavigate();
  const q = useQuery({ queryKey: ["order-anomalies", type], queryFn: () => api.anomalies(type) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (q.data.length === 0) return <EmptyState label={t("ao.anomalyEmpty")} />;
  return (
    <div className="flex flex-col gap-3">
      {q.data.map((row: TrackingAnomalyItem) => {
        const elapsed = row.since ? Math.floor((Date.now() - Date.parse(row.since)) / HOUR_MS) : null;
        return (
          <Panel key={`${row.sellerOrderId}-${row.type}`} className="flex flex-wrap items-center justify-between gap-2">
            <span>
              <span className="font-medium tabular-nums">{row.orderNo}</span>{" "}
              <span className="text-sm text-dim">{t(`ao.type.${row.type}`)}</span>
              <span className="block text-sm text-dim">
                {t("ao.trackingNo")}: {row.trackingNo ?? t("ao.none")} · {t("ao.sellerId")}: {row.sellerId}
              </span>
            </span>
            <span className="flex flex-wrap items-center gap-3">
              {row.since ? <span className="text-sm tabular-nums text-dim">{t("ao.enteredAt")} {row.since.slice(0, 10)}</span> : null}
              {elapsed !== null ? (
                <span className={`text-sm font-medium tabular-nums ${elapsed >= OVERDUE_HOURS ? "text-urgency-text" : "text-dim"}`}>
                  {t("ao.elapsed", { hours: elapsed })}
                </span>
              ) : null}
              <Badge label={t(`order.status.${row.status}`)} />
              <Button variant="ghost" onClick={() => void navigate({ to: "/sellers/$id", params: { id: String(row.sellerId) } })}>
                {t("ao.callSeller")}
              </Button>
            </span>
          </Panel>
        );
      })}
      <Muted>{t("ao.footnote")}</Muted>
    </div>
  );
}
