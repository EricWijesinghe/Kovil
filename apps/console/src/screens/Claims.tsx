import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState, type FormEvent } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { ReturnView } from "../api/returns";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";
import { canRequestForcedRefund, isPastDeadline, parseRefundAmount } from "../claims/claimRules";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Field, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";

/** Claims mediation (A-16): buyer objected to a seller rejection and asked Kovil for help. */
export function ClaimsScreen() {
  return <Gate min="STAFF">{() => <ClaimsView />}</Gate>;
}

function ClaimsView() {
  const [selected, setSelected] = useState<string>();
  const q = useQuery({ queryKey: ["claims", "help-requests"], queryFn: () => api.helpRequests() });

  return (
    <>
      <PageTitle>{t("claims.title")}</PageTitle>
      <Muted>{t("claims.subtitle")}</Muted>
      <div className="mb-4 mt-4 flex flex-wrap gap-2" role="tablist">
        <Link to="/chat/escalations" className="glass min-h-11 rounded-xl px-4 py-2.5 font-semibold">{t("chatDeadline.tab.overdue")}</Link>
        <Button variant="primary" role="tab" aria-selected="true">{t("chatDeadline.tab.help")}</Button>
      </div>
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("claims.empty")} /> : null}
      <div className="grid gap-4 md:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)]">
        <ul className="flex flex-col gap-2">
          {(q.data ?? []).map((c) => (
            <li key={c.id}>
              <button type="button" aria-pressed={c.id === selected} onClick={() => setSelected(c.id)} className="w-full text-start">
                <Panel className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-sm tabular-nums">{c.id.slice(0, 8)} · {t(`ret.reason.${c.reasonCode}`)}</span>
                  <span className="flex gap-2">
                    <Badge label={t(`ret.kind.${c.kind}`)} />
                    {isPastDeadline(c.helpEscalationDueAt, Date.now()) ? <Badge label={t("claims.overdue")} tone="danger" /> : null}
                  </span>
                </Panel>
              </button>
            </li>
          ))}
        </ul>
        {selected ? <ClaimDetail key={selected} view={(q.data ?? []).find((c) => c.id === selected)} /> : <Muted>{t("claims.pickOne")}</Muted>}
      </div>
    </>
  );
}

/** Questionnaire of the claim plus the discretionary refund request (needs finance approval). */
function ClaimDetail({ view }: { view: ReturnView | undefined }) {
  const qc = useQueryClient();
  const [amount, setAmount] = useState(view?.refundAmountKrw ? String(view.refundAmountKrw) : "");
  const [reason, setReason] = useState("");
  const [notice, setNotice] = useState<string>();
  const [busy, setBusy] = useState(false);
  if (!view) return <Muted>{t("claims.pickOne")}</Muted>;

  const parsed = parseRefundAmount(amount);
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (parsed === null || !canRequestForcedRefund(parsed, reason)) {
      setNotice(t("claims.requiredFields"));
      return;
    }
    setBusy(true);
    try {
      await api.requestForcedRefund(view.id, { amountKrw: parsed, reason: reason.trim() });
      setNotice(t("claims.requested"));
      setReason("");
      await qc.invalidateQueries({ queryKey: ["forced-refunds"] });
    } catch (err) {
      setNotice(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Panel className="flex flex-col gap-3 text-sm">
      <h2 className="text-lg font-medium">{t("claims.questionnaire")}</h2>
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 tabular-nums">
        <dt>{t("claims.order")}</dt><dd>{view.orderId.slice(0, 8)}</dd>
        <dt>{t("claims.kind")}</dt><dd>{t(`ret.kind.${view.kind}`)}</dd>
        <dt>{t("ret.reasonLabel")}</dt><dd>{t(`ret.reason.${view.reasonCode}`)}</dd>
        <dt>{t("claims.sellerRejection")}</dt><dd>{view.rejectReason ?? t("claims.none")}</dd>
        <dt>{t("claims.wanted")}</dt><dd>{view.refundAmountKrw === null ? t("ret.noRefund") : formatKrw(view.refundAmountKrw)}</dd>
        <dt>{t("claims.helpRequestedAt")}</dt><dd>{view.helpRequestedAt ? new Date(view.helpRequestedAt).toLocaleString(undefined) : t("claims.none")}</dd>
      </dl>
      <form className="flex flex-col gap-3 border-t border-black/10 pt-3" onSubmit={submit}>
        <h3 className="font-medium">{t("claims.forcedRefund")}</h3>
        <Field label={t("claims.amount")} inputMode="numeric" value={amount} onChange={(e) => setAmount(e.target.value)} />
        <TextArea label={t("claims.reason")} value={reason} maxLength={500} onChange={(e) => setReason(e.target.value)} />
        <p className="text-xs text-dim">{t("claims.approvalNote")}</p>
        <Button variant="danger" type="submit" disabled={busy}>{t("claims.requestForcedRefund")}</Button>
        {notice ? <p role="status" className="text-sm">{notice}</p> : null}
      </form>
    </Panel>
  );
}
