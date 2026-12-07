import { Badge, GlassCard, Txt } from "@kovil/ui";
import type { ReturnView } from "../api/sellerOps";
import { useT } from "../i18n";
import { InspectionActions } from "./InspectionActions";
import { ReturnDecision } from "./ReturnDecision";
import { canDecide, canInspect, statusKey } from "./returns";

/** One return request: status, then the action its state allows (approve/reject or inspection). */
export function ReturnCard({ row, onChanged }: { row: ReturnView; onChanged: () => void }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Badge label={t(statusKey(row.status))} />
      <Txt>{t(`sellerOps.returns.kind.${row.kind}`)} · {t(`sellerOps.returns.reason.${row.reasonCode}`)} × {row.qty}</Txt>
      {canDecide(row) ? <ReturnDecision id={row.id} onChanged={onChanged} /> : null}
      {canInspect(row) ? <InspectionActions id={row.id} onChanged={onChanged} /> : null}
    </GlassCard>
  );
}
