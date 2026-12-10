import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { PaymentRefunds, PgCancelCheck } from "../api/types";
import { formatDateTime, formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { canRunPgCheck, pgCheckMessage } from "./financeRules";
import { Button, Failed, Field, Loading, Muted, Panel } from "../ui/primitives";

const CELL = "px-3 py-2.5 text-sm tabular-nums";
const SMALL = "h-8 px-3 text-xs";

/** 환불 tab: cancellations of one order, with the certificate resend and the PG check (10-business-day rule). */
export function RefundLookupPanel() {
  const qc = useQueryClient();
  const [orderId, setOrderId] = useState("");
  const [overseasOnly, setOverseasOnly] = useState(true);
  const [submitted, setSubmitted] = useState<string>();
  const [notice, setNotice] = useState<string>();
  const q = useQuery({
    queryKey: ["refunds", submitted, overseasOnly],
    queryFn: () => api.refundLookup(submitted ?? "", overseasOnly),
    enabled: Boolean(submitted),
  });

  const resend = async (paymentId: string) => {
    setNotice(undefined);
    try {
      await api.resendCertificate(paymentId);
      setNotice(t("fin.resent"));
      await qc.invalidateQueries({ queryKey: ["refunds"] });
    } catch (e) {
      setNotice(errorMessage(e));
    }
  };

  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-end gap-3">
        <Field label={t("fin.refunds.orderId")} value={orderId} onChange={(e) => setOrderId(e.target.value.trim())} />
        <label className="flex h-10 items-center gap-2 text-sm">
          <input type="checkbox" checked={overseasOnly} onChange={(e) => setOverseasOnly(e.target.checked)} />
          {t("fin.refunds.overseasOnly")}
        </label>
        <Button onClick={() => setSubmitted(orderId)} disabled={orderId === ""}>{t("fin.refunds.search")}</Button>
      </div>
      {notice ? <p role="status" className="text-sm">{notice}</p> : null}
      {q.isFetching ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <Muted>{t("fin.refunds.empty")}</Muted> : null}
      {q.data && q.data.length > 0 ? (
        <table className="w-full border-collapse text-left">
          <thead className="text-xs text-dim">
            <tr>
              <th className={CELL}>{t("finance.refunds.col.canceledAt")}</th>
              <th className={CELL}>{t("finance.refunds.col.order")}</th>
              <th className={CELL}>{t("finance.refunds.col.method")}</th>
              <th className={`${CELL} text-right`}>{t("finance.refunds.col.amount")}</th>
              <th className={CELL}>{t("finance.refunds.col.approvalNo")}</th>
              <th className={CELL}>{t("finance.refunds.col.help")}</th>
              <th className={CELL} />
            </tr>
          </thead>
          <tbody>
            {q.data.map((p) => (
              <RefundRow key={p.paymentId} payment={p} onResend={() => void resend(p.paymentId)} />
            ))}
          </tbody>
        </table>
      ) : null}
    </Panel>
  );
}

function RefundRow({ payment: p, onResend }: { payment: PaymentRefunds; onResend: () => void }) {
  const approvals = p.refunds.map((r) => r.approvalNo).filter((n): n is string => n !== null);
  const check = useMutation<PgCancelCheck, Error, void>({ mutationFn: () => api.pgCancelCheck(p.paymentId) });
  const pgEligible = canRunPgCheck(p);
  const message = check.data ? pgCheckMessage(check.data) : null;
  return (
    <tr className="border-t border-black/10">
      <td className={CELL}>{p.canceledAt ? formatDateTime(p.canceledAt) : t("fin.refunds.notCanceled")}</td>
      <td className={CELL}>{p.orderId}</td>
      <td className={CELL}>{p.overseasCard ? t("fin.refunds.overseas") : t("fin.refunds.domestic")}</td>
      <td className={`${CELL} text-right`}>{formatKrw(p.refundedKrw)}</td>
      <td className={CELL}>{approvals.length > 0 ? approvals.join(", ") : <span className="text-dim">{t("fin.refunds.noApprovalNo")}</span>}</td>
      <td className={CELL}>
        {message ? <span role="status">{t(message.key, message.args)}</span> : "—"}
        {check.isError ? <Failed message={errorMessage(check.error)} retryLabel={t("c.retry")} onRetry={() => check.reset()} /> : null}
      </td>
      <td className={`${CELL} flex flex-wrap justify-end gap-1.5`}>
        {pgEligible ? (
          <Button className={SMALL} disabled={check.isPending} onClick={() => check.mutate()}>{t("fin.refunds.pgCheck.run")}</Button>
        ) : null}
        <Button variant="ghost" className={SMALL} disabled={p.refunds.length === 0} onClick={onResend}>
          {t("fin.refunds.resend")}
        </Button>
      </td>
    </tr>
  );
}
