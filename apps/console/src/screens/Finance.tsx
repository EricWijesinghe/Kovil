import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { reportDateParam } from "../payouts/payoutRules";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Field, Loading, PageTitle, Panel } from "../ui/primitives";
import { ExceptionQueuePanel, VirtualAccountPanel } from "./FinancePayments";
import { DiscretionaryApprovals } from "../claims/DiscretionaryApprovals";
import { createClaimApi } from "../claims/claimApi";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";

export function FinanceScreen() {
  return <Gate min="ADMIN">{() => <FinanceView />}</Gate>;
}

function FinanceView() {
  return (
    <>
      <PageTitle>{t("fin.title")}</PageTitle>
      <VirtualAccountPanel />
      <ExceptionQueuePanel />
      <RefundLookupPanel />
      <DiscretionaryPanel />
      <WeeklyStatementPanel />
    </>
  );
}

const claimApi = createClaimApi(createApiClient(env, navigator.language));

/** A-16 approvals: discretionary refunds CS requested on help-requested claims. */
function DiscretionaryPanel() {
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("finance.discretionary.title")}</h2>
      <DiscretionaryApprovals api={claimApi} />
    </Panel>
  );
}

function RefundLookupPanel() {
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
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("fin.refunds.title")}</h2>
      <Field label={t("fin.refunds.orderId")} value={orderId} onChange={(e) => setOrderId(e.target.value.trim())} />
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={overseasOnly} onChange={(e) => setOverseasOnly(e.target.checked)} />
        {t("fin.refunds.overseasOnly")}
      </label>
      <Button onClick={() => setSubmitted(orderId)} disabled={orderId === ""}>{t("fin.refunds.search")}</Button>
      {notice ? <p role="status" className="text-sm">{notice}</p> : null}
      {q.isFetching ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("fin.refunds.empty")} /> : null}
      <ul className="flex flex-col gap-3">
        {(q.data ?? []).map((p) => (
          <li key={p.paymentId}>
            <Panel className="flex flex-col gap-2">
              <span className="flex flex-wrap items-center gap-2">
                <Badge label={p.overseasCard ? t("fin.refunds.overseas") : t("fin.refunds.domestic")} />
                <span className="tabular-nums">
                  {formatKrw(p.refundedKrw)} / {formatKrw(p.amountKrw)}
                </span>
                <span className="text-sm text-dim">{p.status}</span>
              </span>
              {p.refunds.map((r) => (
                <span key={r.refundId} className="text-sm tabular-nums">
                  {formatKrw(r.amountKrw)} · {t("fin.refunds.approvalNo")}: {r.approvalNo ?? "-"}
                </span>
              ))}
              <Button variant="ghost" disabled={p.refunds.length === 0} onClick={() => void resend(p.paymentId)}>
                {t("fin.refunds.resend")}
              </Button>
            </Panel>
          </li>
        ))}
      </ul>
    </Panel>
  );
}

function WeeklyStatementPanel() {
  const [date, setDate] = useState("");
  const [run, setRun] = useState(false);
  const q = useQuery({
    queryKey: ["weekly-statement", date],
    queryFn: () => api.weeklyStatement(reportDateParam(date)),
    enabled: run,
  });
  const rows: [string, number | undefined][] = q.data
    ? [
        [t("fin.statement.payment"), q.data.paymentKrw],
        [t("fin.statement.refund"), q.data.refundKrw],
        [t("fin.statement.commission"), q.data.commissionKrw],
        [t("fin.statement.payable"), q.data.sellerPayableKrw],
        [t("fin.statement.payout"), q.data.payoutKrw],
        [t("fin.statement.net"), q.data.netPayableKrw],
      ]
    : [];
  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("fin.statement.title")}</h2>
      <Field label={t("fin.statement.date")} type="date" value={date} onChange={(e) => setDate(e.target.value)} />
      <Button onClick={() => setRun(true)}>{t("fin.statement.run")}</Button>
      {q.isFetching ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data ? (
        <div className="text-sm tabular-nums">
          <p className="text-dim">
            {q.data.weekStart} – {q.data.weekEnd}
          </p>
          {rows.map(([label, value]) => (
            <p key={label}>
              {label}: {formatKrw(value ?? 0)}
            </p>
          ))}
        </div>
      ) : null}
    </Panel>
  );
}
