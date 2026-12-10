import { Badge, GlassCard, Txt } from "@kovil/ui";
import type { ReturnView } from "../api/sellerOps";
import { useT } from "../i18n";
import { InspectionActions } from "./InspectionActions";
import { ExchangeShipmentForm } from "./ExchangeShipmentForm";
import { ReturnDecision } from "./ReturnDecision";
import { ReturnPickupCopy } from "./ReturnPickupCopy";
import { awaitsReturn, canCopyPickup, canDecide, canInspect, canShipExchange, statusKey } from "./returns";

/** Claim summary card (S-27): reason, desired resolution and quantity, then the state's action. */
export function ReturnCard({ row, onChanged }: { row: ReturnView; onChanged: () => void }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Badge label={t(statusKey(row.status))} />
      <Txt variant="caption">{t("sellerOps.claim.summary")}</Txt>
      <Txt>{t("sellerOps.claim.reason")}: {t(`sellerOps.returns.reason.${row.reasonCode}`)}</Txt>
      <Txt>{t("sellerOps.claim.resolution")}: {t(`sellerOps.returns.kind.${row.kind}`)}</Txt>
      <Txt>{t("sellerOps.claim.quantity")}: {row.qty}</Txt>
      {row.reasonNote ? <Txt>{t("sellerOps.claim.note")}: {row.reasonNote}</Txt> : null}
      {canDecide(row) ? <ReturnDecision id={row.id} onChanged={onChanged} /> : null}
      {row.status === "REJECTED" && row.rejectReason ? <Txt>{t("sellerOps.reject.rejectedBy")}: {row.rejectReason}</Txt> : null}
      {row.helpRequestedAt ? <Txt variant="caption">{t("sellerOps.reject.helpRequested")}</Txt> : null}
      {canCopyPickup(row) ? <ReturnPickupCopy id={row.id} /> : null}
      {awaitsReturn(row) ? <Txt accessibilityRole="text">{t("sellerOps.claim.awaitingReturn")}</Txt> : null}
      {awaitsReturn(row) && row.pickupTrackingNo ? <Txt>{t("sellerOps.claim.returnTracking", { number: row.pickupTrackingNo })}</Txt> : null}
      {canInspect(row) && row.kind === "RETURN" ? <Txt accessibilityRole="text">{t("sellerOps.returns.autoRefundNotice")}</Txt> : null}
      {canInspect(row) ? <InspectionActions id={row.id} kind={row.kind} onChanged={onChanged} /> : null}
      {canShipExchange(row) ? <ExchangeShipmentForm id={row.id} onChanged={onChanged} /> : null}
    </GlassCard>
  );
}
