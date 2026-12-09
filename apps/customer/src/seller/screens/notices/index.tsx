import { Empty, Failed, GlassCard, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import { getSellerPenalties, type PenaltyView } from "../../../api/sellerOps";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { isExposureLimited, warningReasonKey } from "../../penalties";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; penalty: PenaltyView };

/** Notices and warning history (S-31): exposure status, cumulative count, then each warning. */
export default function SellerNoticesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", penalty: { warnings: [], cumulative: 0, exposureBlockedUntil: null } });
      return;
    }
    setState({ status: "loading" });
    getSellerPenalties(token)
      .then((penalty) => setState({ status: "ready", penalty }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const { penalty } = state;
  const limited = isExposureLimited(penalty, new Date());
  return (
    <Screen>
      <Txt variant="title">{t("sellerNotices.title")}</Txt>
      <GlassCard>
        <Txt variant="caption">{t("sellerNotices.exposure.rule")}</Txt>
        <Txt tone={limited ? color.danger : undefined}>
          {limited
            ? t("sellerNotices.exposure.limited", { date: (penalty.exposureBlockedUntil ?? "").slice(0, 10) })
            : t("sellerNotices.exposure.normal")}
        </Txt>
        <Txt>{t("sellerNotices.warnings.cumulative", { count: penalty.cumulative })}</Txt>
      </GlassCard>
      <Txt variant="caption" dim>{t("sellerNotices.warnings.title")}</Txt>
      {penalty.warnings.length === 0 ? <Empty text={t("sellerNotices.warnings.empty")} /> : null}
      {penalty.warnings.map((w) => (
        <GlassCard key={w.id}>
          <Txt>{t(warningReasonKey(w.kind))}</Txt>
          <Txt variant="caption" dim>{w.createdAt.slice(0, 10)}</Txt>
        </GlassCard>
      ))}
    </Screen>
  );
}
