import { useMutation, useQueryClient } from "@tanstack/react-query";
import { errorMessage } from "../api/errors";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { ReasonModal } from "../ui/ReasonModal";
import type { ClaimApi, ReturnClaim } from "./claimApi";
import { KvRow } from "./KvRow";

interface ForceRefundDialogProps {
  api: ClaimApi;
  claim: ReturnClaim;
  amountKrw: number;
  onClose: () => void;
  onDone: () => void;
}

/**
 * Danger modal (A-16 직권 환불 요청). Confirming creates a request for finance approval; no money moves here.
 * The amount is the claim's refund amount, and the reason is the reason the API requires.
 */
export function ForceRefundDialog({ api, claim, amountKrw, onClose, onDone }: ForceRefundDialogProps) {
  const qc = useQueryClient();
  const m = useMutation({
    mutationFn: (reason: string) => api.requestDiscretionary(claim.id, { amountKrw, reason }),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: ["claims", "pending-refunds"] });
      onDone();
    },
  });
  const confirm = (reason: string) => {
    if (!m.isPending) m.mutate(reason);
  };
  const details = (
    <div className="flex flex-col gap-2 text-sm text-ink">
      <KvRow label={t("claim.q.order")} value={`${claim.orderId.slice(0, 8)} · ${formatKrw(amountKrw)}`} />
      <KvRow label={t("claim.refund.method")} value="—" />
      <KvRow label={t("claim.refund.settlement")} value={t("claim.refund.deduct", { amount: formatKrw(amountKrw) })} />
      {m.isError ? <p role="alert" className="text-danger">{errorMessage(m.error)}</p> : null}
    </div>
  );
  return (
    <ReasonModal
      title={t("claim.discretionary.title")}
      body={t("claim.refund.note")}
      details={details}
      confirmLabel={t("claim.refund.confirm")}
      onConfirm={confirm}
      onCancel={onClose}
    />
  );
}
