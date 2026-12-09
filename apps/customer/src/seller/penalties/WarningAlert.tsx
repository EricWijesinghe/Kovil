import { GlassCard, Txt, color } from "@kovil/ui";
import { useT } from "../../i18n";
import { warningAlert } from "./logic";
import type { PenaltyStatus } from "./penaltiesApi";

/** Today's-tasks alert for sold-out warnings and the new-product exposure block (S-31). */
export function WarningAlert({ status }: { status: PenaltyStatus }) {
  const { t } = useT();
  const alert = warningAlert(status);
  if (!alert) return null;
  return (
    <GlassCard>
      <Txt variant="bodyLg" tone={color.danger}>{t(alert.key, { count: alert.count, limit: alert.limit })}</Txt>
    </GlassCard>
  );
}
