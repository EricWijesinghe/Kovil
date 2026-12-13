import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { errorMessage } from "../api/errors";
import { withStepUp } from "../auth/stepUp";
import { useStepUp } from "../auth/StepUpModal";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Button, Failed, Loading, Muted, Panel } from "../ui/primitives";
import type { ClaimApi, DiscretionaryRefund } from "./claimApi";

/** A-16 finance queue: approve (refund runs) or reject a discretionary request. The requester cannot decide it. */
export function DiscretionaryApprovals({ api }: { api: ClaimApi }) {
  const q = useQuery({ queryKey: ["claims", "pending-refunds"], queryFn: () => api.pendingRefunds() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (q.data.length === 0) return <Muted>{t("finance.discretionary.empty")}</Muted>;
  return (
    <ul className="flex flex-col gap-2">
      {q.data.map((r) => (
        <li key={r.id}>
          <ApprovalRow api={api} request={r} />
        </li>
      ))}
    </ul>
  );
}

function ApprovalRow({ api, request }: { api: ClaimApi; request: DiscretionaryRefund }) {
  const qc = useQueryClient();
  const refresh = () => qc.invalidateQueries({ queryKey: ["claims", "pending-refunds"] });
  const { prompt, modal } = useStepUp();
  // Approval runs the refund, so it always goes through TOTP step-up (server-enforced).
  const approve = useMutation({
    mutationFn: () => withStepUp((token) => api.approve(request.id, undefined, token), prompt, api.stepUp),
    onSuccess: refresh,
  });
  const reject = useMutation({ mutationFn: () => api.reject(request.id), onSuccess: refresh });
  const busy = approve.isPending || reject.isPending;
  const error = approve.error ?? reject.error;
  return (
    <Panel className="flex flex-wrap items-center justify-between gap-2">
      <span className="flex flex-col gap-0.5 text-sm">
        <span className="font-medium tabular-nums">{t("finance.discretionary.order", { id: request.orderId.slice(0, 8) })}</span>
        <span className="text-dim">{request.reason}</span>
        <span className="text-dim">{t("finance.discretionary.requester", { id: request.requestedBy })} · {request.requestedAt.slice(0, 16)}</span>
        {error ? <span role="alert" className="text-danger">{errorMessage(error)}</span> : null}
      </span>
      <span className="flex items-center gap-2">
        <span className="tabular-nums text-action-text">{formatKrw(request.amountKrw)}</span>
        <Button variant="ghost" disabled={busy} onClick={() => reject.mutate()}>{t("finance.discretionary.reject")}</Button>
        <Button variant="danger" disabled={busy} onClick={() => approve.mutate()}>{t("finance.discretionary.approve")}</Button>
      </span>
      {modal}
    </Panel>
  );
}
