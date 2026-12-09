import { Badge, GlassCard, Txt } from "@kovil/ui";
import type { ReturnView } from "../api/sellerOps";
import { useT } from "../i18n";
import { InspectionActions } from "./InspectionActions";
import { ReturnDecision } from "./ReturnDecision";
import { ReturnPickup } from "./ReturnPickup";
import { ReturnReceive } from "./ReturnReceive";
import { awaitsReturn, canConfirmReturn, canDecide, canInspect, canRegisterPickup, statusKey } from "./returns";

/** Claim summary card (S-27, S-29): reason, resolution, then the step the claim is in. */
export function ReturnCard({ row, onChanged }: { row: ReturnView; onChanged: () => void }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Badge label={t(statusKey(row.status))} />
      <Txt variant="caption">{t("sellerOps.claim.summary")}</Txt>
      <Txt>{t("sellerOps.claim.reason")}: {t(`sellerOps.returns.reason.${row.reasonCode}`)}</Txt>
      <Txt>{t("sellerOps.claim.resolution")}: {t(`sellerOps.returns.kind.${row.kind}`)}</Txt>
      <Txt>{t("sellerOps.claim.quantity")}: {row.qty}</Txt>
      {row.pickupCarrier ? (
        <Txt>{t("sellerOps.returns.pickup.current", { carrier: t(`sellerOps.returns.carrier.${row.pickupCarrier}`), trackingNo: row.pickupTrackingNo ?? "" })}</Txt>
      ) : null}
      {row.exchangeTrackingNo ? (
        <Txt>{t("sellerOps.returns.exchange.current", { carrier: t(`sellerOps.returns.carrier.${row.exchangeCarrier ?? ""}`), trackingNo: row.exchangeTrackingNo })}</Txt>
      ) : null}
      {canDecide(row) ? <ReturnDecision id={row.id} onChanged={onChanged} /> : null}
      {awaitsReturn(row) ? <Txt accessibilityRole="text">{t("sellerOps.claim.awaitingReturn")}</Txt> : null}
      {canRegisterPickup(row) ? <ReturnPickup id={row.id} onChanged={onChanged} /> : null}
      {canConfirmReturn(row) ? <ReturnReceive id={row.id} onChanged={onChanged} /> : null}
      {canInspect(row) ? <InspectionActions id={row.id} kind={row.kind} onChanged={onChanged} /> : null}
    </GlassCard>
  );
}
