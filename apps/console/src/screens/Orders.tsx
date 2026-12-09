import { useState, type FormEvent } from "react";
import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import type { OrderSearch } from "../api/admin";
import type { TrackingAnomalyItem, TrackingAnomalyType } from "../api/types";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Failed, Field, Loading, PageTitle, Panel, EmptyState } from "../ui/primitives";
import { orderTimeline, refundState } from "../orders/orderRules";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { LOCALE } from "../i18n/useT";

const ANOMALY_TYPES: TrackingAnomalyType[] = ["MISSING_ENTRY", "NOT_COLLECTED_48H", "DELIVERED_NO_COLLECTION", "DUPLICATE_TRACKING"];
type Tab = "all" | TrackingAnomalyType;
const TABS: Tab[] = ["all", ...ANOMALY_TYPES];

/** Staff orders (STAFF+): order search by number, tracking number or seller, and the invoice anomaly monitor. */
export function OrdersScreen() {
  return <Gate min="STAFF">{() => <OrdersView />}</Gate>;
}

function OrdersView() {
  const [tab, setTab] = useState<Tab>("all");
  const [draft, setDraft] = useState<OrderSearch>({});
  const [applied, setApplied] = useState<OrderSearch>({});
  const [selected, setSelected] = useState<string>();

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
          </Button>
        ))}
      </div>
      {tab === "all" ? (
        <>
          <form className="mb-4 grid gap-3 sm:grid-cols-5" onSubmit={submit}>
            <Field label={t("ao.orderNo")} value={draft.orderNo ?? ""} onChange={(e) => setDraft({ ...draft, orderNo: e.target.value })} />
            <Field label={t("ao.trackingNo")} value={draft.trackingNo ?? ""} onChange={(e) => setDraft({ ...draft, trackingNo: e.target.value })} />
            <Field label={t("ao.sellerId")} inputMode="numeric" value={draft.sellerId ?? ""} onChange={(e) => setDraft({ ...draft, sellerId: e.target.value })} />
            <Field label={t("ao.buyerId")} value={draft.buyerId ?? ""} onChange={(e) => setDraft({ ...draft, buyerId: e.target.value })} />
            <div className="flex items-end">
              <Button type="submit">{t("ao.search")}</Button>
            </div>
          </form>
          <CursorList
            queryKey={["orders", applied]}
            fetchPage={(cursor) => api.orders(cursor, applied)}
            emptyLabel={t("o.queueEmpty")}
            renderItem={(o) => (
              <button type="button" aria-pressed={o.id === selected} onClick={() => setSelected(o.id)} className="w-full text-start">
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
              </button>
            )}
          />
          {selected ? <OrderDetail id={selected} /> : null}
        </>
      ) : (
        <AnomalyList type={tab} />
      )}
    </>
  );
}

function AnomalyList({ type }: { type: TrackingAnomalyType }) {
  const q = useQuery({ queryKey: ["order-anomalies", type], queryFn: () => api.anomalies(type) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (q.data.length === 0) return <EmptyState label={t("ao.anomalyEmpty")} />;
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
          <span className="flex items-center gap-3">
            {row.since ? <span className="text-sm tabular-nums text-dim">{row.since.slice(0, 10)}</span> : null}
            <Badge label={t(`order.status.${row.status}`)} />
          </span>
        </Panel>
      ))}
    </div>
  );
}

/** Detail panel of the order search: payment, refund state and status history. */
function OrderDetail({ id }: { id: string }) {
  const q = useQuery({ queryKey: ["order-detail", id], queryFn: () => api.orderDetail(id) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const o = q.data;
  return (
    <Panel className="mt-4 flex flex-col gap-3 text-sm">
      <h2 className="text-lg font-medium tabular-nums">{o.orderNo}</h2>
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 tabular-nums">
        <dt>{t("ao.payment")}</dt>
        <dd>{o.paymentMethod ? `${o.paymentMethod} · ${formatKrw(o.totalKrw)}` : t("ao.none")}</dd>
        <dt>{t("ao.refund")}</dt>
        <dd>{t(`ao.refundState.${refundState(o)}`)}{o.refundedKrw > 0 ? ` · ${formatKrw(o.refundedKrw)}` : ""}</dd>
        <dt>{t("ao.buyerId")}</dt><dd>{o.buyerId.slice(0, 8)}</dd>
      </dl>
      <ol aria-label={t("ao.history")} className="flex flex-col gap-1">
        {orderTimeline(o).map((s) => (
          <li key={`${s.step}-${s.at}`}>
            <b>{t(`ao.step.${s.step}`)}</b> <span className="text-dim">{new Date(s.at).toLocaleString(LOCALE)}</span>
          </li>
        ))}
      </ol>
    </Panel>
  );
}
