import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { ForcedRefund } from "../api/types";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { ReasonModal } from "../ui/ReasonModal";
import { Button, EmptyState, Failed, Loading, Muted, PageTitle, Panel } from "../ui/primitives";

const FINANCE_PERMISSION = "finance:refund:approve";

/** Finance queue of discretionary refunds (A-16). Approval runs the refund; the requester cannot approve. */
export function ForcedRefundsScreen() {
  return <Gate min="STAFF" perm={FINANCE_PERMISSION}>{() => <ForcedRefundQueue />}</Gate>;
}

function ForcedRefundQueue() {
  const qc = useQueryClient();
  const { prompt, modal } = useStepUp();
  const [notice, setNotice] = useState<string>();
  const [rejecting, setRejecting] = useState<ForcedRefund>();
  const q = useQuery({ queryKey: ["forced-refunds", "PENDING"], queryFn: () => api.forcedRefunds("PENDING") });

  const refresh = () => qc.invalidateQueries({ queryKey: ["forced-refunds"] });

  const approve = async (row: ForcedRefund) => {
    setNotice(undefined);
    try {
      await withStepUp((token) => api.approveForcedRefund(row.id, token), prompt, api.stepUp);
      setNotice(t("forcedRefund.approved"));
      await refresh();
    } catch (e) {
      setNotice(errorMessage(e));
    }
  };

  const reject = async (row: ForcedRefund, reason: string) => {
    setRejecting(undefined);
    try {
      await api.rejectForcedRefund(row.id, reason);
      setNotice(t("forcedRefund.rejected"));
      await refresh();
    } catch (e) {
      setNotice(errorMessage(e));
    }
  };

  return (
    <>
      <PageTitle>{t("forcedRefund.title")}</PageTitle>
      <Muted>{t("forcedRefund.subtitle")}</Muted>
      {notice ? <p role="status" className="mt-3 text-sm">{notice}</p> : null}
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("forcedRefund.empty")} /> : null}
      <ul className="mt-4 flex flex-col gap-3">
        {(q.data ?? []).map((row) => (
          <li key={row.id}>
            <Panel className="flex flex-wrap items-center justify-between gap-3 text-sm">
              <span className="flex flex-col gap-0.5">
                <span className="tabular-nums font-medium">{row.orderId.slice(0, 8)} · {formatKrw(row.amountKrw)}</span>
                <span className="text-dim">{row.reason}</span>
                <span className="text-xs text-dim tabular-nums">{t("forcedRefund.requestedBy", { id: row.requestedBy })} · {new Date(row.requestedAt).toLocaleString(undefined)}</span>
              </span>
              <span className="flex gap-2">
                <Button variant="ghost" onClick={() => setRejecting(row)}>{t("forcedRefund.reject")}</Button>
                <Button variant="danger" onClick={() => void approve(row)}>{t("forcedRefund.approve")}</Button>
              </span>
            </Panel>
          </li>
        ))}
      </ul>
      {rejecting ? (
        <ReasonModal
          title={t("forcedRefund.reject")}
          body={t("forcedRefund.rejectBody")}
          confirmLabel={t("forcedRefund.reject")}
          onConfirm={(reason) => void reject(rejecting, reason)}
          onCancel={() => setRejecting(undefined)}
        />
      ) : null}
      {modal}
    </>
  );
}
