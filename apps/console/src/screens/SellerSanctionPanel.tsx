import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { opsApi, type SellerSanctionKind } from "../api/ops";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { ReasonModal } from "../ui/ReasonModal";
import { Button, Muted, Panel } from "../ui/primitives";

interface SanctionAction {
  kind: SellerSanctionKind;
  /** Red confirm modal. */
  danger: boolean;
  /** Solid red button; otherwise an outline button. */
  solid: boolean;
}

/** Prototype order: 경고, 노출 제한 (outline), then the red suspensions. Each one opens a confirm with a reason. */
const ACTIONS: readonly SanctionAction[] = [
  { kind: "WARN", danger: false, solid: false },
  { kind: "EXPOSURE_BLOCK", danger: true, solid: false },
  { kind: "SELLING_SUSPENSION", danger: true, solid: true },
  { kind: "ACCOUNT_SUSPENSION", danger: true, solid: true },
];

interface SellerSanctionPanelProps {
  targetUserId: string;
  shopName: string;
  /** Open seller orders; null while metrics are still loading (shown as a dash). */
  openOrders: number | null;
}

/** Warn or suspend the seller. The server rejects a blank reason, and the modal requires one too. */
export function SellerSanctionPanel({ targetUserId, shopName, openOrders }: SellerSanctionPanelProps) {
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
      <div className="flex flex-col gap-2">
        {ACTIONS.map((a) => (
          <Button
            key={a.kind}
            variant={a.solid ? "danger" : "ghost"}
            disabled={m.isPending}
            onClick={() => setPending(a.kind)}
          >
            {t(`ops.sellers.sanction.action.${a.kind}`)}
          </Button>
        ))}
      </div>
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      {m.isSuccess ? <Muted>{t("ops.sellers.sanction.done")}</Muted> : null}
      {action ? (
        <ReasonModal
          title={t(`ops.sellers.sanction.title.${action.kind}`, { shop: shopName })}
          body={t(`ops.sellers.sanction.body.${action.kind}`, { orders: openOrders ?? "—" })}
          confirmLabel={t(`ops.sellers.sanction.action.${action.kind}`)}
          danger={action.danger}
          onConfirm={(reason) => m.mutate({ kind: action.kind, reason })}
          onCancel={() => setPending(null)}
        />
      ) : null}
    </Panel>
  );
}
