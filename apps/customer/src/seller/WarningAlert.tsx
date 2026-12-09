import { Button, GlassCard, Txt, color } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { useEffect, useState } from "react";
import { getSellerPenalties, type PenaltyView } from "../api/sellerOps";
import { DEMO, USE_MOCK } from "../api/config";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { hasWarnings } from "./penalties";

/** Today's tasks warning alert (S-31): shown only when the seller has at least one warning. */
export function WarningAlert() {
  const { t } = useT();
  const { token } = useSession();
  const [penalty, setPenalty] = useState<PenaltyView | null>(null);

  useEffect(() => {
    if (!token || (USE_MOCK && !DEMO)) return;
    getSellerPenalties(token).then(setPenalty).catch(() => setPenalty(null));
  }, [token]);

  if (!penalty || !hasWarnings(penalty)) return null;
  return (
    <GlassCard>
      <Txt tone={color.danger}>{t("sellerNotices.alert.title")}</Txt>
      <Txt>{t("sellerNotices.warnings.cumulative", { count: penalty.cumulative })}</Txt>
      <Button label={t("sellerNotices.alert.view")} kind="glass"
        onPress={() => router.navigate("/(seller)/notices" as Href)} />
    </GlassCard>
  );
}
