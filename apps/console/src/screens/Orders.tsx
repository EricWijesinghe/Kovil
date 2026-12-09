import { useState, type FormEvent } from "react";
import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import type { OrderSearch } from "../api/admin";
import type { TrackingAnomalyItem, TrackingAnomalyType } from "../api/types";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel, EmptyState } from "../ui/primitives";
import { t } from "../i18n/useT";
import { formatDateTime, formatKrw } from "../i18n/format";

const ANOMALY_TYPES: TrackingAnomalyType[] = ["MISSING_ENTRY", "NOT_COLLECTED_48H", "DELIVERED_NO_COLLECTION", "DUPLICATE_TRACKING"];
type Tab = "all" | TrackingAnomalyType;
const TABS: Tab[] = ["all", ...ANOMALY_TYPES];

/** Staff orders (STAFF+): order search by number, tracking number, seller or member, order detail, and the invoice anomaly monitor. */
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
            <Field label={t("ao.buyerId")} value={draft.buyerId ?? ""} onChange={(e) => setDraft({ ...draft, buyerId: e.target.value.trim() })} />
            <div className="flex items-end">
              <Button type="submit">{t("ao.search")}</Button>
            </div>
          </form>
          {selected ? <OrderDetail orderId={selected} onClose={() => setSelected(undefined)} /> : null}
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
                  <Button variant="ghost" onClick={() => setSelected(o.id)}>{t("ao.detail.open")}</Button>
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

/** Order detail: status history from the order timestamps, and the payments with refund approvals. */
export function OrderDetail({ orderId, onClose }: { orderId: string; onClose: () => void }) {
  const detail = useQuery({ queryKey: ["order-detail", orderId], queryFn: () => api.orderDetail(orderId) });
  const payments = useQuery({ queryKey: ["order-payments", orderId], queryFn: () => api.orderPayments(orderId) });
  const failed = detail.isError ? detail.error : payments.isError ? payments.error : null;
  if (failed) return <Failed message={errorMessage(failed)} retryLabel={t("c.retry")} onRetry={() => void detail.refetch()} />;
  if (!detail.data || !payments.data) return <Loading label={t("c.loading")} />;
  const { order, history } = detail.data;
  return (
    <Panel className="mb-4 flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="font-medium">
          {t("ao.detail.title")} · <span className="tabular-nums">{order.orderNo}</span>
        </h2>
        <Button variant="ghost" onClick={onClose}>{t("ao.detail.close")}</Button>
      </div>
      <p className="text-sm text-dim">
        {t("ao.buyerId")}: <span className="tabular-nums">{order.buyerId}</span> · {formatKrw(order.totalKrw)} · <Badge label={t(`order.status.${order.status}`)} />
      </p>
      <section className="flex flex-col gap-1">
        <h3 className="text-sm font-medium">{t("ao.detail.history")}</h3>
        {history.length === 0 ? <Muted>{t("ao.detail.noHistory")}</Muted> : null}
        <ol className="flex flex-col gap-1 text-sm">
          {history.map((h) => (
            <li key={`${h.status}-${h.at}`} className="tabular-nums">
              {t(`order.status.${h.status}`)} · {formatDateTime(h.at)}
            </li>
          ))}
        </ol>
      </section>
      <section className="flex flex-col gap-2">
        <h3 className="text-sm font-medium">{t("ao.detail.payments")}</h3>
        {payments.data.length === 0 ? <Muted>{t("ao.detail.noPayments")}</Muted> : null}
        {payments.data.map((p) => (
          <div key={p.paymentId} className="flex flex-col gap-1 text-sm">
            <span className="tabular-nums">
              {p.overseasCard ? t("fin.refunds.overseas") : t("fin.refunds.domestic")} · {formatKrw(p.refundedKrw)} / {formatKrw(p.amountKrw)} · {p.status}
            </span>
            {p.canceledAt ? <span className="text-dim">{t("fin.refunds.canceledAt")}: {formatDateTime(p.canceledAt)}</span> : null}
            {p.refunds.map((r) => (
              <span key={r.refundId} className="tabular-nums">
                {formatKrw(r.amountKrw)} · {t("fin.refunds.approvalNo")}: {r.approvalNo ?? t("fin.refunds.noApprovalNo")}
              </span>
            ))}
          </div>
        ))}
      </section>
    </Panel>
  );
}
