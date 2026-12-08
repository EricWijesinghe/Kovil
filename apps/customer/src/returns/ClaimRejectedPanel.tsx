import { Button, GlassCard, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { requestReturnHelp, type ReturnView } from "../api/returns";
import { useT } from "../i18n";

/** Rejected claim: the seller's reason plus the Kovil help request and its escalation deadline. */
export function ClaimRejectedPanel({ token, item, onUpdated }: { token: string; item: ReturnView; onUpdated: (next: ReturnView) => void }) {
  const { t } = useT();
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const ask = async () => {
    setBusy(true);
    setFailed(false);
    try {
      onUpdated(await requestReturnHelp(token, item.id));
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("claim.rejected.reason")}</Txt>
      <Txt>{item.rejectReason ?? t("claim.rejected.noReason")}</Txt>
      {item.helpRequestedAt === null ? (
        <Button label={t("claim.rejected.getHelp")} kind="glass" busy={busy} onPress={() => void ask()} />
      ) : (
        <Txt variant="caption" dim>{t("claim.help.requested", { date: (item.helpEscalationDueAt ?? "").slice(0, 10) })}</Txt>
      )}
      {failed ? <Txt variant="caption" tone={color.urgency.text} accessibilityLiveRegion="polite">{t("claim.help.error")}</Txt> : null}
    </GlassCard>
  );
}
