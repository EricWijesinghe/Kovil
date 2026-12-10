import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { formatDateTime, formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Badge, Button, Failed, Loading, Muted, Panel } from "../ui/primitives";

/** A-17/A-18 order detail: status history, payment receipts with refund approvals, seller shipment groups and totals. */
export function OrderDetailPanel({ orderId, onClose }: { orderId: string; onClose: () => void }) {
  const q = useQuery({ queryKey: ["order-detail", orderId], queryFn: () => api.orderDetail(orderId) });
  const refunds = useQuery({ queryKey: ["order-payments", orderId], queryFn: () => api.orderPayments(orderId) });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  const o = q.data;
  return (
    <Panel className="flex flex-col gap-4" strong>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-base font-semibold tabular-nums">{t("ao.detail.title", { orderNo: o.orderNo })}</h2>
        <span className="flex items-center gap-2">
          <Badge label={t(`order.status.${o.status}`)} />
          <Button variant="ghost" onClick={onClose}>{t("ao.detail.close")}</Button>
        </span>
      </div>
      <dl className="grid grid-cols-2 gap-x-4 gap-y-2 text-sm sm:grid-cols-4">
        <Kv label={t("ao.detail.items")} value={formatKrw(o.itemsKrw)} />
        <Kv label={t("ao.detail.discount")} value={formatKrw(o.discountKrw)} />
        <Kv label={t("ao.detail.shipping")} value={formatKrw(o.shippingKrw)} />
        <Kv label={t("ao.detail.total")} value={formatKrw(o.totalKrw)} />
        <Kv label={t("ao.detail.buyer")} value={o.buyerId ?? t("ao.none")} />
        <Kv label={t("ao.detail.createdAt")} value={o.createdAt.slice(0, 16)} />
        <Kv label={t("ao.detail.paidAt")} value={o.paidAt ? o.paidAt.slice(0, 16) : t("ao.none")} />
      </dl>
      <section className="flex flex-col gap-1">
        <h3 className="text-sm font-medium text-dim">{t("ao.detail.history")}</h3>
        {o.history.length === 0 ? <Muted>{t("ao.detail.noHistory")}</Muted> : null}
        <ol className="flex flex-col gap-1 text-sm">
          {o.history.map((h) => (
            <li key={`${h.status}-${h.at}`} className="tabular-nums">
              {t(`order.status.${h.status}`)} · {formatDateTime(h.at)}
            </li>
          ))}
        </ol>
      </section>
      <section className="flex flex-col gap-2">
        <h3 className="text-sm font-medium text-dim">{t("ao.detail.sellers")}</h3>
        {o.sellers.length === 0 ? <Muted>{t("ao.detail.noSellers")}</Muted> : null}
        {o.sellers.map((s) => (
          <div key={s.id} className="flex flex-wrap items-center justify-between gap-2 text-sm">
            <span>
              <span className="font-medium">{t("ao.seller")} {s.sellerId}</span>
              <span className="block text-dim">{t("ao.detail.carrier")}: {s.carrierCode ?? t("ao.none")} · {t("ao.detail.tracking")}: {s.trackingNo ?? t("ao.none")}</span>
            </span>
            <Badge label={t(`order.status.${s.status}`)} />
          </div>
        ))}
      </section>
      <section className="flex flex-col gap-2">
        <h3 className="text-sm font-medium text-dim">{t("ao.detail.payments")}</h3>
        {o.payments.length === 0 ? <Muted>{t("ao.detail.noPayments")}</Muted> : null}
        {o.payments.map((p) => (
          <div key={p.paymentId} className="flex flex-wrap items-center justify-between gap-2 text-sm">
            <span>
              {p.method} · <span className="tabular-nums">{formatKrw(p.amountKrw)}</span>
              {p.approvedAt ? <span className="block text-dim">{p.approvedAt.slice(0, 16)}</span> : null}
            </span>
            <span className="flex items-center gap-2">
              {p.cardReceiptUrl ? <a href={p.cardReceiptUrl} target="_blank" rel="noreferrer" className="text-action-text">{t("ao.detail.receiptCard")}</a> : null}
              {p.cashReceiptUrl ? <a href={p.cashReceiptUrl} target="_blank" rel="noreferrer" className="text-action-text">{t("ao.detail.receiptCash")}</a> : null}
              <Badge label={p.status} />
            </span>
          </div>
        ))}
        {refunds.isError ? <Failed message={errorMessage(refunds.error)} retryLabel={t("c.retry")} onRetry={() => void refunds.refetch()} /> : null}
        {(refunds.data ?? []).map((p) => (
          <div key={`refunds-${p.paymentId}`} className="flex flex-col gap-1 text-sm">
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

function Kv({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-dim">{label}</dt>
      <dd className="tabular-nums">{value}</dd>
    </div>
  );
}
