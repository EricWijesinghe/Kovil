import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { PaymentExceptionRow } from "../api/types";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Badge, Button, EmptyState, Failed, Field, Loading, Panel } from "../ui/primitives";

const VA_STATES = ["WAITING_FOR_DEPOSIT", "CONFIRMED", "EXPIRED", "FAILED"] as const;

/** Virtual accounts issued for VBANK payments, filtered by deposit status. */
export function VirtualAccountPanel() {
  const [status, setStatus] = useState<(typeof VA_STATES)[number]>("WAITING_FOR_DEPOSIT");
  const q = useQuery({
    queryKey: ["admin-virtual-accounts", status],
    queryFn: () => api.virtualAccounts(status),
  });

  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("finPay.va.title")}</h2>
      <label className="flex items-center gap-2 text-sm">
        {t("finPay.va.status")}
        <select value={status} onChange={(e) => setStatus(e.target.value as (typeof VA_STATES)[number])}>
          {VA_STATES.map((s) => (
            <option key={s} value={s}>
              {t(`finPay.va.states.${s}`)}
            </option>
          ))}
        </select>
      </label>
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("finPay.va.empty")} /> : null}
      <ul className="flex flex-col gap-2">
        {(q.data ?? []).map((va) => (
          <li key={va.intentId} className="flex flex-wrap items-center gap-2 text-sm tabular-nums">
            <Badge label={t(`finPay.va.states.${va.state}`)} />
            <span>{formatKrw(va.amountKrw)}</span>
            <span>{va.bankCode} {va.accountNumber}</span>
            {va.dueAt ? <span className="text-dim">{t("finPay.va.dueAt")}: {new Date(va.dueAt).toLocaleString()}</span> : null}
          </li>
        ))}
      </ul>
    </Panel>
  );
}

/** Payment exceptions (overpayment, amount mismatch, refund-account error) awaiting a refund decision. */
export function ExceptionQueuePanel() {
  const qc = useQueryClient();
  const { prompt, modal } = useStepUp();
  const [reasons, setReasons] = useState<Record<string, string>>({});
  const [busyId, setBusyId] = useState<string>();
  const [notice, setNotice] = useState<string>();
  const q = useQuery({
    queryKey: ["admin-payment-exceptions", "OPEN"],
    queryFn: () => api.paymentExceptions("OPEN"),
  });

  const refund = async (row: PaymentExceptionRow) => {
    const reason = (reasons[row.id] ?? "").trim();
    if (reason === "") {
      setNotice(t("finPay.exceptions.reasonRequired"));
      return;
    }
    setNotice(undefined);
    setBusyId(row.id);
    try {
      await withStepUp(
        (token) => api.refundException(row.id, { reason }, token),
        prompt,
        api.stepUp,
      );
      setNotice(t("finPay.exceptions.refunded"));
      await qc.invalidateQueries({ queryKey: ["admin-payment-exceptions"] });
    } catch (e) {
      setNotice(errorMessage(e));
    } finally {
      setBusyId(undefined);
    }
  };

  return (
    <Panel className="mt-6 flex flex-col gap-3">
      <h2 className="text-lg font-medium">{t("finPay.exceptions.title")}</h2>
      {notice ? <p role="status" className="text-sm">{notice}</p> : null}
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("finPay.exceptions.empty")} /> : null}
      <ul className="flex flex-col gap-3">
        {(q.data ?? []).map((row) => (
          <li key={row.id}>
            <Panel className="flex flex-col gap-2">
              <span className="flex flex-wrap items-center gap-2">
                <Badge label={t(`finPay.exceptions.kinds.${row.kind}`)} />
                <span className="tabular-nums">{formatKrw(row.amountKrw)}</span>
              </span>
              <Field
                label={t("finPay.exceptions.reason")}
                value={reasons[row.id] ?? ""}
                onChange={(e) => setReasons({ ...reasons, [row.id]: e.target.value })}
              />
              <Button disabled={busyId === row.id} onClick={() => void refund(row)}>
                {t("finPay.exceptions.refund")}
              </Button>
            </Panel>
          </li>
        ))}
      </ul>
      {modal}
    </Panel>
  );
}
