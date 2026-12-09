import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams } from "@tanstack/react-router";
import { useState } from "react";
import { opsApi, type SellerSanctionKind } from "../api/ops";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Loading, Muted, Panel, PageTitle, TextArea } from "../ui/primitives";
import { t } from "../i18n/useT";
import { canSubmitReason } from "../ops/opsRules";
import { KycBlock } from "./SellerApplications";
import { RevealPanel } from "../userLookup/RevealPanel";

const SANCTION_KINDS: SellerSanctionKind[] = ["WARN", "SELLING_SUSPENSION", "ACCOUNT_SUSPENSION"];

export function SellerDetailScreen() {
  return (
    <Gate min="STAFF">{() => <SellerDetailBody />}</Gate>
  );
}

function SellerDetailBody() {
  const { id = "" } = useParams({ strict: false });
  const q = useQuery({ queryKey: ["seller-kyc", id], queryFn: () => opsApi.sellerKyc(id), enabled: id !== "" });
  const perms = usePermissions(true);
  const canSanction = hasPermission(perms.data, "trust:sanction:write");
  if (q.isPending) return <Loading label={t("ops.sellers.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("ops.sellers.retry")} onRetry={() => q.refetch()} />;
  const seller = q.data;
  return (
    <>
      <Link to="/sellers" className="text-sm text-dim hover:text-ink">{t("ops.sellers.back")}</Link>
      <PageTitle>{seller.shopName}</PageTitle>
      <Panel className="flex flex-col gap-3">
        <KycBlock kyc={seller.kyc} />
      </Panel>
      <Panel className="flex flex-col gap-3">
        <h2 className="font-medium">{t("ao.action.callSeller")}</h2>
        <RevealPanel userId={seller.userPublicId} />
      </Panel>
      {canSanction ? <SanctionPanel targetUserId={seller.userPublicId} /> : null}
    </>
  );
}

/** Warn, restrict selling, or suspend the account. Reason is required; server rejects blank. */
function SanctionPanel({ targetUserId }: { targetUserId: string }) {
  const qc = useQueryClient();
  const [kind, setKind] = useState<SellerSanctionKind>("WARN");
  const [reason, setReason] = useState("");
  const m = useMutation({
    mutationFn: () => opsApi.issueSellerSanction({ subjectType: "USER", targetPublicId: targetUserId, kind, reason: reason.trim() }),
    onSuccess: () => {
      setReason("");
      qc.invalidateQueries({ queryKey: ["seller-kyc"] });
    },
  });
  return (
    <Panel className="flex flex-col gap-3">
      <h2 className="font-medium">{t("ops.sellers.sanction.title")}</h2>
      <fieldset className="flex flex-wrap gap-2">
        <legend className="text-sm text-dim">{t("ops.sellers.kindLabel")}</legend>
        {SANCTION_KINDS.map((k) => (
          <label key={k} className="flex items-center gap-1 text-sm">
            <input type="radio" name="sanction-kind" value={k} checked={kind === k} onChange={() => setKind(k)} />
            {t(`ops.sellers.kind.${k}`)}
          </label>
        ))}
      </fieldset>
      <TextArea label={t("ops.sellers.reasonLabel")} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      {m.isSuccess ? <Muted>{t("ops.sellers.sanction.done")}</Muted> : null}
      <div>
        <Button variant="danger" disabled={m.isPending || !canSubmitReason(reason)} onClick={() => m.mutate()}>
          {t("ops.sellers.sanction.confirm")}
        </Button>
      </div>
    </Panel>
  );
}
