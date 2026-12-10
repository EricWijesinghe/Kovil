import { useMutation, useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { AdminOrderDetail, PaymentRefunds } from "../api/types";
import { formatDateTime, formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Badge, Button, Failed, Loading } from "../ui/primitives";
import { DASH, SM_OUTLINE, cancelInfo, certifiablePaymentId, cardLabel, formatRateBp } from "./orderDrawerRules";
import { Kv, OrderTimeline } from "./OrderDrawerParts";

/** A-18 order detail drawer: right-side panel with payment, fee rates stored at order time, cancel info and status timeline. */
export function OrderDetailPanel({ orderId, onClose }: { orderId: string; onClose: () => void }) {
  const q = useQuery({ queryKey: ["order-detail", orderId], queryFn: () => api.orderDetail(orderId) });
  const payments = useQuery({ queryKey: ["order-payments", orderId], queryFn: () => api.orderPayments(orderId) });
  return (
    <>
      <div aria-hidden="true" onClick={onClose} className="fixed inset-0 z-30 bg-black/30" />
    <aside role="dialog" aria-label={t("ao.detail.drawer")} className="fixed inset-y-0 right-0 z-40 flex w-full max-w-md flex-col gap-5 overflow-y-auto border-l border-hairline bg-white p-6">
      <div className="flex items-center justify-between gap-2">
        <h2 className="text-lg font-semibold tabular-nums">{q.data?.orderNo ?? ""}</h2>
        <Button variant="ghost" onClick={onClose}>{t("ao.detail.close")}</Button>
      </div>
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data ? (
        <DrawerBody
          order={q.data}
          payments={payments.data ?? []}
          paymentsError={payments.isError ? errorMessage(payments.error) : null}
          onRetryPayments={() => void payments.refetch()}
        />
      ) : null}
    </aside>
    </>
  );
}

function DrawerBody({
  order,
  payments,
  paymentsError,
  onRetryPayments,
}: {
  order: AdminOrderDetail;
  payments: PaymentRefunds[];
  paymentsError: string | null;
  onRetryPayments: () => void;
}) {
  const cancel = cancelInfo(payments);
  const paid = order.payments[0];
  const certPaymentId = certifiablePaymentId(payments);
  const resend = useMutation<void, Error, string>({ mutationFn: (id) => api.resendCertificate(id) });
  const sendCertificate = () => {
    if (certPaymentId !== null) resend.mutate(certPaymentId);
  };
  const rates = order.sellers.length === 0
    ? DASH
    : order.sellers.map((s) => t("ao.detail.rateLine", { sale: formatRateBp(s.commissionRateBp), pg: formatRateBp(s.pgFeeRateBp) })).join(" / ");
  return (
    <>
      <Badge label={t(`order.status.${order.status}`)} tone={order.status === "CANCELLED" ? "danger" : "neutral"} />
      <dl className="grid grid-cols-2 gap-x-4 gap-y-3 text-sm">
        <Kv label={t("ao.detail.payment")} value={paid ? `${paid.method} · ${formatKrw(paid.amountKrw)}` : DASH} />
        <Kv label={t("ao.detail.card")} value={paid ? cardLabel(paid.cardBrand, paid.cardLast4) : DASH} />
        <Kv label={t("ao.detail.couponDiscount")} value={formatKrw(order.discountKrw)} />
        <Kv label={t("ao.detail.buyer")} value={order.buyerId ? `${order.buyerId.slice(0, 8)}…` : DASH} />
        <Kv label={t("ao.detail.rates")} value={rates} />
        <Kv label={t("ao.detail.canceledAt")} value={cancel.canceledAt ? formatDateTime(cancel.canceledAt) : DASH} />
        <Kv label={t("ao.detail.approvalNo")} value={cancel.approvalNo ?? DASH} />
      </dl>
      {paymentsError ? <Failed message={paymentsError} retryLabel={t("c.retry")} onRetry={onRetryPayments} /> : null}
      <OrderTimeline history={order.history} />
      {resend.isSuccess ? <p role="status" className="text-sm">{t("ao.detail.resent")}</p> : null}
      {resend.isError ? <Failed message={errorMessage(resend.error)} retryLabel={t("c.retry")} onRetry={sendCertificate} /> : null}
      <div className="flex flex-wrap gap-2">
        <button
          type="button"
          disabled={certPaymentId === null || resend.isPending}
          onClick={sendCertificate}
          className={`${SM_OUTLINE} disabled:opacity-50`}
        >
          {t("ao.detail.resendCertificate")}
        </button>
        <Link to="/chat/escalations" className={SM_OUTLINE}>{t("ao.detail.viewChat")}</Link>
      </div>
    </>
  );
}
