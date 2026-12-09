import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, PageTitle, Panel, EmptyState } from "../ui/primitives";
import { useSession } from "../auth/useSession";
import { canDecidePayout, canProposePayoutBatch, needsStepUp, PAYOUT_STATUSES, reportDateParam } from "../payouts/payoutRules";
import type { Payout, PayoutStatus } from "../api/types";

export function PayoutsScreen() {
  return (
    <Gate min="STAFF">{() => <PayoutsView />}</Gate>
  );
}

function PayoutsView() {
  const me = useSession();
  const qc = useQueryClient();
  const [status, setStatus] = useState<PayoutStatus>("PROPOSED");
  const [busyId, setBusyId] = useState<string>();
  const [error, setError] = useState<string>();
  const [notice, setNotice] = useState<string>();
  const q = useQuery({ queryKey: ["payouts", status], queryFn: () => api.payouts(status) });
  const { prompt, modal } = useStepUp();

  const decide = async (p: Payout, action: "approve" | "reject") => {
    setBusyId(p.id);
    setError(undefined);
    try {
      if (action === "approve") await withStepUp((token) => api.approvePayout(p.id, token), prompt, api.stepUp);
      else await api.rejectPayout(p.id);
      await qc.invalidateQueries({ queryKey: ["payouts"] });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusyId(undefined);
    }
  };

  const proposeBatch = async () => {
    setError(undefined);
    setNotice(undefined);
    try {
      const result = await api.proposePayoutBatch();
      setNotice(t("pay.batchCreated", { count: result.proposed }));
      await qc.invalidateQueries({ queryKey: ["payouts"] });
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  return (
    <>
      <PageTitle>{t("pay.title")}</PageTitle>
      {modal}
      {me && canProposePayoutBatch(me.role) ? (
        <Button className="mb-4" onClick={() => void proposeBatch()}>{t("pay.proposeBatch")}</Button>
      ) : null}
      {notice ? <p role="status" className="mb-3 text-sm">{notice}</p> : null}
      <div role="tablist" className="mb-4 flex flex-wrap gap-2">
        {PAYOUT_STATUSES.map((s) => (
          <Button key={s} role="tab" variant={s === status ? "primary" : "ghost"} aria-selected={s === status} onClick={() => setStatus(s)}>
            {t(`st.${s}`)}
          </Button>
        ))}
      </div>
      {error ? <p role="alert" className="mb-3 text-sm text-danger">{error}</p> : null}
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("pay.empty")} /> : null}
      <ul className="flex flex-col gap-3">
        {(q.data ?? []).map((p) => (
          <li key={p.id}>
            <Panel className="flex flex-wrap items-center justify-between gap-2">
              <span>
                <span className="tabular-nums text-action-text">{formatKrw(p.amountKrw)}</span>{" "}
                <span className="text-sm text-dim">{p.sellerId}</span>
                {needsStepUp(p.amountKrw) ? <span className="ms-2 text-sm">{t("pay.stepUpHint")}</span> : null}
              </span>
              <span className="flex items-center gap-2">
                <Badge label={t(`st.${p.status}`)} />
                {me && canDecidePayout(p, me.role) ? (
                  <>
                    <Button variant="trust" disabled={busyId === p.id} onClick={() => void decide(p, "approve")}>{t("o.approve")}</Button>
                    <Button variant="danger" disabled={busyId === p.id} onClick={() => void decide(p, "reject")}>{t("o.reject")}</Button>
                  </>
                ) : null}
              </span>
            </Panel>
          </li>
        ))}
      </ul>
      <ReconciliationPanel />
    </>
  );
}

function ReconciliationPanel() {
  const [date, setDate] = useState("");
  const [run, setRun] = useState(false);
  const q = useQuery({
    queryKey: ["reconciliation", date],
    queryFn: () => api.reconciliation(reportDateParam(date)),
    enabled: run,
  });
  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("pay.reconciliation")}</h2>
      <Field label={t("pay.reportDate")} type="date" value={date} onChange={(e) => setDate(e.target.value)} />
      <Button onClick={() => setRun(true)}>{t("pay.runReport")}</Button>
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data ? (
        <div className="text-sm tabular-nums">
          <p>{t("pay.paymentsKrw")}: {formatKrw(q.data.paymentsKrw)}</p>
          <p>{t("pay.pgClearingKrw")}: {formatKrw(q.data.pgClearingPostedKrw)}</p>
          <p className={q.data.unbalancedJournals === 0 ? "text-success" : "text-danger"}>
            {t("pay.unbalanced")}: {q.data.unbalancedJournals}
          </p>
        </div>
      ) : null}
    </Panel>
  );
}
