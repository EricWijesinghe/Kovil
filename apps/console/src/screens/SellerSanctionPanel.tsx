import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { opsApi, type SellerSanctionKind } from "../api/ops";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { ReasonModal } from "../ui/ReasonModal";
import { Button, Muted, Panel } from "../ui/primitives";

/** Each sanction is dangerous: red button, then a confirm dialog that needs a reason. */
const ACTIONS: Array<{ kind: SellerSanctionKind; labelKey: string; titleKey: string; bodyKey: string }> = [
  { kind: "WARN", labelKey: "ops.sellers.sanction.action.WARN", titleKey: "ops.sellers.sanction.title.WARN", bodyKey: "ops.sellers.sanction.body.WARN" },
  { kind: "SELLING_SUSPENSION", labelKey: "ops.sellers.sanction.action.SELLING_SUSPENSION", titleKey: "ops.sellers.sanction.title.SELLING_SUSPENSION", bodyKey: "ops.sellers.sanction.body.SELLING_SUSPENSION" },
  { kind: "ACCOUNT_SUSPENSION", labelKey: "ops.sellers.sanction.action.ACCOUNT_SUSPENSION", titleKey: "ops.sellers.sanction.title.ACCOUNT_SUSPENSION", bodyKey: "ops.sellers.sanction.body.ACCOUNT_SUSPENSION" },
];

/** Warn, restrict selling, or suspend the account. Server rejects a blank reason. */
export function SellerSanctionPanel({ targetUserId }: { targetUserId: string }) {
  const qc = useQueryClient();
  const [pending, setPending] = useState<SellerSanctionKind | null>(null);
  const m = useMutation({
    mutationFn: (input: { kind: SellerSanctionKind; reason: string }) =>
      opsApi.issueSellerSanction({ subjectType: "USER", targetPublicId: targetUserId, kind: input.kind, reason: input.reason }),
    onSuccess: () => {
      setPending(null);
      void qc.invalidateQueries({ queryKey: ["seller-kyc"] });
      void qc.invalidateQueries({ queryKey: ["seller-metrics"] });
    },
  });
  const action = ACTIONS.find((a) => a.kind === pending);
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("ops.sellers.sanction.heading")}</h2>
      <Muted>{t("ops.sellers.sanction.hint")}</Muted>
      <div className="flex flex-wrap gap-2">
        {ACTIONS.map((a) => (
          <Button key={a.kind} variant="danger" disabled={m.isPending} onClick={() => setPending(a.kind)}>
            {t(a.labelKey)}
          </Button>
        ))}
      </div>
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      {m.isSuccess ? <Muted>{t("ops.sellers.sanction.done")}</Muted> : null}
      {action ? (
        <ReasonModal
          title={t(action.titleKey)}
          body={t(action.bodyKey)}
          confirmLabel={t("ops.sellers.sanction.confirm")}
          onConfirm={(reason) => m.mutate({ kind: action.kind, reason })}
          onCancel={() => setPending(null)}
        />
      ) : null}
    </Panel>
  );
}
