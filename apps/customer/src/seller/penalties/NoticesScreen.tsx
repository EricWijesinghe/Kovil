import { Empty, GlassCard, ListSkeleton, Screen, Txt } from "@kovil/ui";
import { useEffect, useState } from "react";
import { DEMO, USE_MOCK } from "../../api/config";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { getPenaltyStatus, listSellerNotices, type NoticeView, type PenaltyStatus } from "./penaltiesApi";
import { isoDate } from "./logic";
import { WarningAlert } from "./WarningAlert";

type State =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; notices: NoticeView[]; penalties: PenaltyStatus };

/** Seller notices (commission changes with 30 days notice) and the full warning history (S-31, S-34). */
export default function SellerNoticesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", notices: [], penalties: { warningsSinceBlock: 0, warningLimit: 3, exposureBlockedUntil: null, history: [] } });
      return;
    }
    setState({ status: "loading" });
    Promise.all([listSellerNotices(token), getPenaltyStatus(token)])
      .then(([notices, penalties]) => setState({ status: "ready", notices, penalties }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Txt variant="caption" dim>{t("order.errorGeneric")}</Txt></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerNotices.title")}</Txt>
      <WarningAlert status={state.penalties} />
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerNotices.notices")}</Txt>
        {state.notices.length === 0 ? <Empty text={t("sellerNotices.noNotices")} /> : null}
        {state.notices.map((n) => (
          <Txt key={n.id} variant="body">
            {t("sellerNotices.commission", { rate: n.ratePercent, date: isoDate(n.effectiveAt) })}
          </Txt>
        ))}
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerNotices.history")}</Txt>
        {state.penalties.history.length === 0 ? <Empty text={t("sellerNotices.noHistory")} /> : null}
        {state.penalties.history.map((e) => (
          <Txt key={`${e.kind}-${e.createdAt}`} variant="body">
            {t(`sellerNotices.penalty.${e.kind}`)} · {isoDate(e.createdAt)}
          </Txt>
        ))}
      </GlassCard>
    </Screen>
  );
}
