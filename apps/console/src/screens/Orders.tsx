import { useState, type FormEvent } from "react";
import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import type { OrderSearch } from "../api/admin";
import type { AdminOrderDetail, AdminOrderItem, TrackingAnomalyItem, TrackingAnomalyType } from "../api/types";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, EmptyState, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";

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
            <Field label={t("ao.buyer")} value={draft.buyer ?? ""} onChange={(e) => setDraft({ ...draft, buyer: e.target.value.trim() })} />
            <div className="flex items-end">
              <Button type="submit">{t("ao.search")}</Button>
            </div>
          </form>
          {selected ? <OrderDetailPanel id={selected} onClose={() => setSelected(undefined)} /> : null}
          <CursorList
            queryKey={["orders", applied]}
            fetchPage={(cursor) => api.orders(cursor, applied)}
            emptyLabel={t("o.queueEmpty")}
            renderItem={(o) => <OrderRow order={o} onOpen={() => setSelected(o.id)} />}
          />
        </>
      ) : (
        <AnomalyList type={tab} />
      )}
    </>
  );
}

function OrderRow({ order: o, onOpen }: { order: AdminOrderItem; onOpen: () => void }) {
  return (
    <Panel className="flex flex-wrap items-center justify-between gap-2">
      <span>
        <span className="font-medium tabular-nums">{o.orderNo}</span>{" "}
        <span className="text-sm text-dim">{t("cn.orderPlaced")} {o.createdAt.slice(0, 10)}</span>
        <span className="block text-sm text-dim">{t("order.sellerCount", { count: o.sellerCount })} · {o.buyerId.slice(0, 8)}</span>
      </span>
      <span className="flex items-center gap-3">
        <span className="tabular-nums text-action-text">{formatKrw(o.totalKrw)}</span>
        <Badge label={t(`order.status.${o.status}`)} />
        <Button variant="ghost" onClick={onOpen}>{t("ao.detail")}</Button>
      </span>
    </Panel>
  );
}

/** Payment, status history and refund info of one order (A-17, A-18). */
function OrderDetailPanel({ id, onClose }: { id: string; onClose: () => void }) {
  const q = useQuery({ queryKey: ["order-detail", id], queryFn: () => api.orderDetail(id) });
  return (
    <Panel className="mb-4 flex flex-col gap-3">
      <div className="flex items-center justify-between">
        <h2 className="text-lg font-medium">{t("ao.detailTitle")}</h2>
        <Button variant="ghost" onClick={onClose}>{t("ao.close")}</Button>
      </div>
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data ? <OrderDetailBody order={q.data} /> : null}
    </Panel>
  );
}

function OrderDetailBody({ order: o }: { order: AdminOrderDetail }) {
  return (
    <div className="flex flex-col gap-3 text-sm tabular-nums">
      <p>
        <span className="font-medium">{o.orderNo}</span> · <Badge label={t(`order.status.${o.status}`)} /> · {t("ao.buyer")}: {o.buyerId.slice(0, 8)}
      </p>
      <p>
        {t("ao.items")} {formatKrw(o.itemsKrw)} · {t("ao.discount")} −{formatKrw(o.discountKrw)} · {t("ao.shipping")} {formatKrw(o.shippingKrw)} ·{" "}
        {t("ao.total")} {formatKrw(o.totalKrw)}
      </p>
      <h3 className="font-medium">{t("ao.payments")}</h3>
      {o.payments.length === 0 ? <Muted>{t("ao.noPayments")}</Muted> : null}
      {o.payments.map((p) => (
        <p key={p.paymentId} className="flex flex-wrap items-center gap-2">
          <Badge label={p.status} />
          {p.overseasCard ? <Badge label={t("fin.refunds.overseas")} /> : null}
          {formatKrw(p.amountKrw)} · {t("ao.refunded")} {formatKrw(p.refundedKrw)}
          {p.canceledAt ? <span className="text-dim">{t("ao.canceledAt")} {p.canceledAt.slice(0, 16).replace("T", " ")}</span> : null}
        </p>
      ))}
      <p>{t("ao.refundTotal")}: {formatKrw(o.refundedKrw)}</p>
      <h3 className="font-medium">{t("ao.history")}</h3>
      <ol className="flex flex-col gap-1">
        {o.history.map((e) => (
          <li key={`${e.status}-${e.at}`}>
            {t(`order.status.${e.status}`)} · <span className="text-dim">{e.at.slice(0, 16).replace("T", " ")}</span>
          </li>
        ))}
      </ol>
    </div>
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
