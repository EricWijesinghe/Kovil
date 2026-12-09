import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { formatDateTime, formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Badge, Button, Failed, Loading, Muted } from "../ui/primitives";

/** Order search detail: the order's payments with refund amounts, cancel times and approval numbers. */
export function OrderRefundDetail({ orderId }: { orderId: string }) {
  const [open, setOpen] = useState(false);
  const q = useQuery({
    queryKey: ["order-refunds", orderId],
    queryFn: () => api.refundLookup(orderId, false),
    enabled: open,
  });
  return (
    <div className="flex w-full flex-col gap-2">
      <Button variant="ghost" aria-expanded={open} onClick={() => setOpen((v) => !v)}>
        {t("ao.refund.toggle")}
      </Button>
      {open && q.isPending ? <Loading label={t("c.loading")} /> : null}
      {open && q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {open && q.data?.length === 0 ? <Muted>{t("ao.refund.none")}</Muted> : null}
      {open
        ? (q.data ?? []).map((p) => (
            <div key={p.paymentId} className="flex flex-col gap-1 text-sm tabular-nums">
              <span className="flex flex-wrap items-center gap-2">
                <Badge label={p.overseasCard ? t("fin.refunds.overseas") : t("fin.refunds.domestic")} />
                <span>{p.status}</span>
                <span>
                  {formatKrw(p.refundedKrw)} / {formatKrw(p.amountKrw)}
                </span>
              </span>
              {p.refunds.map((r) => (
                <span key={r.refundId} className="text-dim">
                  {formatKrw(r.amountKrw)} · {formatDateTime(r.createdAt)} · {t("fin.refunds.approvalNo")}: {r.approvalNo ?? "-"}
                </span>
              ))}
            </div>
          ))
        : null}
    </div>
  );
}
