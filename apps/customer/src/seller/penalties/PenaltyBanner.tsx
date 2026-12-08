import { GlassCard, Txt, color } from "@kovil/ui";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { useAsyncData } from "../money/useAsyncData";
import { bannerFor } from "./logic";
import { getPenaltyStatus } from "./penaltyApi";

/** Warning alert on Today's tasks: response-delay and sold-out warnings, and the 14-day restriction. */
export function PenaltyBanner() {
  const { t } = useT();
  const { token } = useSession();
  const { state } = useAsyncData(getPenaltyStatus, token);
  if (state.status !== "ready") return null;
  const banner = bannerFor(state.data);
  if (banner.kind === "none") return null;
  if (banner.kind === "restricted") {
    return (
      <GlassCard>
        <Txt variant="bodyLg" tone={color.danger}>{t("penalty.restricted.title")}</Txt>
        <Txt variant="caption" dim>{t("penalty.restricted.body", { until: banner.until.slice(0, 10) })}</Txt>
      </GlassCard>
    );
  }
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("penalty.warning.title", { count: banner.count, threshold: banner.threshold })}</Txt>
      <Txt variant="caption" dim>{t("penalty.warning.body")}</Txt>
    </GlassCard>
  );
}
