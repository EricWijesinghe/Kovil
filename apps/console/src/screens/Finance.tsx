import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api, env } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { PaymentRefunds, PgCancelCheck, WeeklyStatement } from "../api/types";
import { formatDateTime, formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { reportDateParam } from "../payouts/payoutRules";
import { SCREEN_MIN_ROLE } from "../auth/policy";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Field, Loading, PageTitle, Panel } from "../ui/primitives";
import { ExceptionQueuePanel, VirtualAccountPanel } from "./FinancePayments";
import { canProposeWeeklyPayout, canRunPgCheck, pgCheckMessage, statementIsEmpty } from "./financeRules";
import { DiscretionaryApprovals } from "../claims/DiscretionaryApprovals";
import { createClaimApi } from "../claims/claimApi";
import { createApiClient } from "../api/client";

export function FinanceScreen() {
  return <Gate min={SCREEN_MIN_ROLE.finance}>{() => <FinanceView />}</Gate>;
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
            <RefundRow payment={p} onResend={() => void resend(p.paymentId)} />
          </li>
        ))}
      </ul>
    </Panel>
  );
}

function RefundRow({ payment: p, onResend }: { payment: PaymentRefunds; onResend: () => void }) {
  return (
    <Panel className="flex flex-col gap-2">
      <span className="flex flex-wrap items-center gap-2">
        <Badge label={p.overseasCard ? t("fin.refunds.overseas") : t("fin.refunds.domestic")} />
        <span className="tabular-nums">
          {formatKrw(p.refundedKrw)} / {formatKrw(p.amountKrw)}
        </span>
        <span className="text-sm text-dim">{p.status}</span>
      </span>
      <span className="text-sm text-dim">
        {t("fin.refunds.canceledAt")}: {p.canceledAt ? formatDateTime(p.canceledAt) : t("fin.refunds.notCanceled")}
      </span>
      {p.refunds.map((r) => (
        <span key={r.refundId} className="text-sm tabular-nums">
          {formatKrw(r.amountKrw)} · {t("fin.refunds.approvalNo")}:{" "}
          {r.approvalNo ?? <span className="text-dim">{t("fin.refunds.noApprovalNo")}</span>}
        </span>
      ))}
      <Button variant="ghost" disabled={p.refunds.length === 0} onClick={onResend}>
        {t("fin.refunds.resend")}
      </Button>
      {canRunPgCheck(p) ? <PgCheckButton paymentId={p.paymentId} /> : null}
    </Panel>
  );
}

/** Overseas card help requests after 10 business days: asks the PG whether the cancel is on its records. */
function PgCheckButton({ paymentId }: { paymentId: string }) {
  const check = useMutation<PgCancelCheck, Error, void>({ mutationFn: () => api.pgCancelCheck(paymentId) });
  const message = check.data ? pgCheckMessage(check.data) : null;
  return (
    <div className="flex flex-col gap-2">
      <Button variant="ghost" disabled={check.isPending} onClick={() => check.mutate()}>
        {t("fin.refunds.pgCheck.run")}
      </Button>
      {message ? <p role="status" className="text-sm">{t(message.key, message.args)}</p> : null}
      {check.isError ? <Failed message={errorMessage(check.error)} retryLabel={t("c.retry")} onRetry={() => check.reset()} /> : null}
    </div>
  );
}

export function WeeklyStatementPanel() {
  const qc = useQueryClient();
  const [date, setDate] = useState("");
  const [run, setRun] = useState(false);
  const day = reportDateParam(date);
  const q = useQuery({
    queryKey: ["weekly-statement", date],
    queryFn: () => api.weeklyStatement(day),
    enabled: run,
  });
  const save = useMutation({
    mutationFn: (d: string) => api.saveWeeklyStatement(d),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["weekly-statement"] }),
  });
  const payout = useMutation({
    mutationFn: (weekStart: string) => api.proposeWeeklyPayout(weekStart),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["weekly-statement"] }),
  });
  const statement: WeeklyStatement | undefined = q.data;
  const rows: [string, number][] = statement
    ? [
        [t("fin.statement.payment"), statement.paymentKrw],
        [t("fin.statement.refund"), statement.refundKrw],
        [t("fin.statement.salesCommission"), statement.salesCommissionKrw],
        [t("fin.statement.paymentCommission"), statement.paymentCommissionKrw],
        [t("fin.statement.couponPoint"), statement.couponPointKrw],
        [t("fin.statement.statement"), statement.statementKrw],
        [t("fin.statement.payable"), statement.sellerPayableKrw],
        [t("fin.statement.payout"), statement.payoutKrw],
        [t("fin.statement.net"), statement.netPayableKrw],
      ]
    : [];
  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("fin.statement.title")}</h2>
      <Field label={t("fin.statement.date")} type="date" value={date} onChange={(e) => setDate(e.target.value)} />
      <Button onClick={() => setRun(true)}>{t("fin.statement.run")}</Button>
      {q.isFetching ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {statement && statementIsEmpty(statement) ? <EmptyState label={t("fin.statement.empty")} /> : null}
      {statement ? (
        <div className="flex flex-col gap-2 text-sm tabular-nums">
          <p className="text-dim">
            {statement.weekStart} – {statement.weekEnd}
            {statement.persisted ? ` · ${t("fin.statement.saved")}` : ` · ${t("fin.statement.notSaved")}`}
          </p>
          {rows.map(([label, value]) => (
            <p key={label}>
              {label}: {formatKrw(value)}
            </p>
          ))}
          {statement.payoutBatchId ? <p role="status">{t("fin.statement.payoutLinked", { batch: statement.payoutBatchId.slice(0, 8) })}</p> : null}
          {!statement.persisted ? (
            <Button variant="ghost" disabled={save.isPending} onClick={() => save.mutate(statement.weekStart)}>
              {t("fin.statement.save")}
            </Button>
          ) : null}
          {canProposeWeeklyPayout(statement) ? (
            <Button variant="ghost" disabled={payout.isPending} onClick={() => payout.mutate(statement.weekStart)}>
              {t("fin.statement.proposePayout")}
            </Button>
          ) : null}
          {payout.isSuccess ? <p role="status">{t("fin.statement.proposed", { count: payout.data.proposed })}</p> : null}
        </div>
      ) : null}
      {save.isError ? <Failed message={errorMessage(save.error)} retryLabel={t("c.retry")} onRetry={() => save.reset()} /> : null}
      {payout.isError ? <Failed message={errorMessage(payout.error)} retryLabel={t("c.retry")} onRetry={() => payout.reset()} /> : null}
    </Panel>
  );
}
