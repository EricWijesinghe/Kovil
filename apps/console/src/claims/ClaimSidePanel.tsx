import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { formatKrw } from "../i18n/format";
import { t } from "../i18n/useT";
import { Badge, Button, Muted, Panel } from "../ui/primitives";
import type { ClaimApi, ReturnClaim } from "./claimApi";
import { ForceRefundDialog } from "./ForceRefundDialog";
import { KvRow } from "./KvRow";

/** Right pane (A-16): questionnaire and the judgment actions. Refund requests go through finance approval. */
export function ClaimSidePanel({ api, claim }: { api: ClaimApi; claim: ReturnClaim }) {
  const [refundOpen, setRefundOpen] = useState(false);
  const [sent, setSent] = useState(false);
  const askSeller = useMutation({ mutationFn: () => api.askSellerOpinion(claim.id) });
  const canRefund = claim.refundAmountKrw !== null;
  return (
    <div className="flex flex-col gap-4">
      <Panel className="flex flex-col gap-2 text-sm">
        <h2 className="font-medium">{t("claim.questionnaire.title")}</h2>
        <KvRow label={t("claim.q.order")} value={claim.orderId.slice(0, 8)} />
        <KvRow label={t("claim.q.kind")} value={t(`claim.kind.${claim.kind}`)} />
        <KvRow label={t("claim.q.buyer")} value={claim.buyerNameMasked ?? t("claim.q.none")} />
        <KvRow label={t("claim.q.inquiry")} value={claim.requestedAt.slice(0, 16)} />
        <KvRow label={t("claim.q.photos")} value={claim.photoCount === null ? "—" : String(claim.photoCount)} />
        <KvRow label={t("claim.q.reason")} value={t(`claim.reason.${claim.reasonCode}`)} />
        <KvRow label={t("claim.q.qty")} value={String(claim.qty)} />
        <KvRow label={t("claim.q.refund")} value={canRefund ? formatKrw(claim.refundAmountKrw ?? 0) : t("claim.q.none")} />
        <KvRow label={t("claim.q.reject")} value={claim.rejectReason ?? t("claim.q.none")} />
        <KvRow label={t("claim.q.help")} value={claim.helpRequestedAt ? claim.helpRequestedAt.slice(0, 16) : t("claim.q.none")} />
        <KvRow label={t("claim.q.due")} value={claim.helpEscalationDueAt ? claim.helpEscalationDueAt.slice(0, 16) : t("claim.q.none")} />
        <Badge label={t(`claim.status.${claim.status}`)} />
      </Panel>
      <Panel className="flex flex-col gap-3">
        <h2 className="font-medium">{t("claim.judge.title")}</h2>
        <Button variant="ghost" className="w-full" disabled={askSeller.isPending || askSeller.isSuccess} onClick={() => askSeller.mutate()}>
          {t("claim.judge.askSeller")}
        </Button>
        {askSeller.isSuccess ? <p role="status" className="text-sm text-success">{t("claim.judge.askSent")}</p> : null}
        {askSeller.isError ? <p role="alert" className="text-sm text-danger">{t("claim.judge.askFailed")}</p> : null}
        <Button variant="danger" className="w-full" disabled={!canRefund} onClick={() => setRefundOpen(true)}>
          {t("claim.judge.refund")}
        </Button>
        <Muted>{t("claim.judge.note")}</Muted>
        {sent ? <p role="status" className="text-sm text-success">{t("claim.discretionary.sent")}</p> : null}
      </Panel>
      {refundOpen && claim.refundAmountKrw !== null ? (
        <ForceRefundDialog
          api={api}
          claim={claim}
          amountKrw={claim.refundAmountKrw}
          onClose={() => setRefundOpen(false)}
          onDone={() => {
            setRefundOpen(false);
            setSent(true);
          }}
        />
      ) : null}
    </div>
  );
}
