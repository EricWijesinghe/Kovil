import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { PaymentRefunds, SellerWeeklyStatement } from "../api/types";
import { canPayStatement, canRequestHelp, cancelAnchor, businessDaysSince, HELP_AFTER_BUSINESS_DAYS, statementFormulaHolds } from "../finance/financeRules";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { reportDateParam } from "../payouts/payoutRules";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { ExceptionQueuePanel, VirtualAccountPanel } from "./FinancePayments";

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
      <SellerStatementsPanel />
    </>
  );
}

/** Instant shown in Korea time, where the payouts and refunds are settled. */
const whenLabel = (iso: string) =>
  new Date(iso).toLocaleString("en-GB", { timeZone: "Asia/Seoul", dateStyle: "medium", timeStyle: "short" });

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
            <RefundRow payment={p} onResend={() => void resend(p.paymentId)} />
          </li>
        ))}
      </ul>
    </Panel>
  );
}

export function RefundRow({ payment: p, onResend }: { payment: PaymentRefunds; onResend: () => void }) {
  const anchor = cancelAnchor(p);
  const now = Date.now();
  const days = anchor ? businessDaysSince(anchor, now) : 0;
  return (
    <Panel className="flex flex-col gap-2">
      <span className="flex flex-wrap items-center gap-2">
        <Badge label={p.overseasCard ? t("fin.refunds.overseas") : t("fin.refunds.domestic")} />
        <span className="tabular-nums">
          {formatKrw(p.refundedKrw)} / {formatKrw(p.amountKrw)}
        </span>
        <span className="text-sm text-dim">{p.status}</span>
      </span>
      <span className="text-sm tabular-nums">
        {t("fin.refunds.canceledAt")}: {p.canceledAt ? whenLabel(p.canceledAt) : t("fin.refunds.notCanceled")}
      </span>
      {p.refunds.map((r) => (
        <span key={r.refundId} className="text-sm tabular-nums">
          {formatKrw(r.amountKrw)} · {whenLabel(r.createdAt)} · {t("fin.refunds.approvalNo")}: {r.approvalNo ?? t("fin.refunds.approvalPending")}
        </span>
      ))}
      {p.refunds.some((r) => r.approvalNo === null) ? <Muted>{t("fin.refunds.approvalPendingHelp")}</Muted> : null}
      <Button variant="ghost" disabled={p.refunds.length === 0} onClick={onResend}>
        {t("fin.refunds.resend")}
      </Button>
      {p.overseasCard ? <HelpRequest payment={p} eligible={canRequestHelp(p, now)} businessDays={days} /> : null}
    </Panel>
  );
}

/** Asks the PG for the cancel record. Enabled after 10 business days; the server re-checks. */
function HelpRequest({ payment: p, eligible, businessDays }: { payment: PaymentRefunds; eligible: boolean; businessDays: number }) {
  const m = useMutation({ mutationFn: () => api.refundHelpCheck(p.paymentId) });
  return (
    <div className="flex flex-col gap-2">
      {eligible ? null : <Muted>{t("fin.refunds.helpNotDue", { days: HELP_AFTER_BUSINESS_DAYS - businessDays })}</Muted>}
      <Button variant="ghost" disabled={!eligible || m.isPending} onClick={() => m.mutate()}>
        {t("fin.refunds.requestHelp")}
      </Button>
      {m.data ? (
        <p role="status" className="text-sm text-dim">
          {m.data.pgCanceled
            ? t("fin.refunds.helpFound", { status: m.data.pgStatus })
            : t("fin.refunds.helpNotFound", { status: m.data.pgStatus })}
        </p>
      ) : null}
      {m.isError ? <Failed message={errorMessage(m.error)} retryLabel={t("c.retry")} onRetry={() => m.reset()} /> : null}
    </div>
  );
}

function SellerStatementsPanel() {
  const qc = useQueryClient();
  const [date, setDate] = useState("");
  const day = reportDateParam(date);
  const q = useQuery({ queryKey: ["seller-statements", day], queryFn: () => api.sellerStatements(day) });
  const issue = useMutation({
    mutationFn: () => api.issueStatements(day),
    onSuccess: (rows) => qc.setQueryData(["seller-statements", day], rows),
  });
  const pay = useMutation({
    mutationFn: (id: string) => api.requestStatementPayout(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["seller-statements"] }),
  });

  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("fin.statement.title")}</h2>
      <Muted>{t("fin.statement.formula")}</Muted>
      <Field label={t("fin.statement.date")} type="date" value={date} onChange={(e) => setDate(e.target.value)} />
      <Button onClick={() => issue.mutate()} disabled={issue.isPending}>{t("fin.statement.run")}</Button>
      {issue.isError ? <Failed message={errorMessage(issue.error)} retryLabel={t("c.retry")} onRetry={() => issue.reset()} /> : null}
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("fin.statement.empty")} /> : null}
      {pay.isError ? <Failed message={errorMessage(pay.error)} retryLabel={t("c.retry")} onRetry={() => pay.reset()} /> : null}
      <ul className="flex flex-col gap-3">
        {(q.data ?? []).map((s) => (
          <li key={s.id}>
            <StatementRow statement={s} onPay={() => pay.mutate(s.id)} paying={pay.isPending} />
          </li>
        ))}
      </ul>
    </Panel>
  );
}

export function StatementRow({ statement: s, onPay, paying }: { statement: SellerWeeklyStatement; onPay: () => void; paying: boolean }) {
  return (
    <Panel className="flex flex-col gap-2 text-sm tabular-nums">
      <span className="flex flex-wrap items-center gap-2">
        <span className="font-medium">{s.sellerId.slice(0, 8)}</span>
        <span className="text-dim">
          {s.weekStart} – {s.weekEnd}
        </span>
        {statementFormulaHolds(s) ? null : <Badge label={t("fin.statement.formulaMismatch")} tone="danger" />}
        {s.payoutId ? <Badge label={t("fin.statement.paid")} /> : null}
      </span>
      <span>
        {t("fin.statement.payment")}: {formatKrw(s.paymentKrw)} · {t("fin.statement.commission")}: −{formatKrw(s.salesCommissionKrw)} ·{" "}
        {t("fin.statement.pgCommission")}: −{formatKrw(s.paymentCommissionKrw)} · {t("fin.statement.couponPoint")}: +{formatKrw(s.couponPointKrw)}
      </span>
      <span className="flex items-center justify-between gap-2">
        <strong>
          {t("fin.statement.payable")}: {formatKrw(s.payableKrw)}
        </strong>
        <Button variant="ghost" disabled={!canPayStatement(s) || paying} onClick={onPay}>
          {t("fin.statement.pay")}
        </Button>
      </span>
    </Panel>
  );
}
