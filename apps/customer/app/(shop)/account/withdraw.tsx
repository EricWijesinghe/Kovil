import { Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { useT } from "../../../src/i18n";
import { DeleteAccountSection } from "../../../src/privacy/DeleteAccountSection";
import { getDeletionBlockers, type DeletionBlockers } from "../../../src/privacy/privacyApi";
import { useSession } from "../../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; data: DeletionBlockers };

/** Leave the platform. Open orders or claims block it; otherwise list what is lost, then confirm. */
export default function WithdrawScreen() {
  const { t } = useT();
  const { token, end } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    getDeletionBlockers(token)
      .then((data) => setState({ status: "ready", data }))
      .catch(() => setState({ status: "error" }));
  }, [token]);
  useEffect(load, [load]);

  if (!token) return null;
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.withdraw.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <Failed text={t("mypage.withdraw.error")} retryLabel={t("c.retry")} onRetry={load} />
      ) : null}
      {state.status === "ready" && state.data.blocked ? (
        <GlassCard>
          <Txt variant="bodyLg">{t("mypage.withdraw.blockedTitle")}</Txt>
          {state.data.openOrders > 0 ? <Txt>{t("mypage.withdraw.blockedOrders", { count: state.data.openOrders })}</Txt> : null}
          {state.data.openClaims > 0 ? <Txt>{t("mypage.withdraw.blockedClaims", { count: state.data.openClaims })}</Txt> : null}
          <Txt variant="caption" dim>{t("mypage.withdraw.blockedHint")}</Txt>
        </GlassCard>
      ) : null}
      {state.status === "ready" && !state.data.blocked ? (
        <>
          <GlassCard>
            <Txt variant="caption" dim>{t("mypage.withdraw.explain")}</Txt>
            <Txt variant="bodyLg">{t("mypage.withdraw.lossTitle")}</Txt>
            {state.data.pointsBalance > 0 ? <Txt>{t("mypage.withdraw.lossPoints", { points: state.data.pointsBalance })}</Txt> : null}
            {state.data.couponCount > 0 ? <Txt>{t("mypage.withdraw.lossCoupons", { count: state.data.couponCount })}</Txt> : null}
            {state.data.pointsBalance === 0 && state.data.couponCount === 0 ? <Txt dim>{t("mypage.withdraw.lossNone")}</Txt> : null}
          </GlassCard>
          <DeleteAccountSection token={token} onDeleted={end} />
        </>
      ) : null}
    </Screen>
  );
}
