import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { useT } from "../../../src/i18n";
import { DeleteAccountSection } from "../../../src/privacy/DeleteAccountSection";
import { getDeletionBlockers, type DeletionBlockers, type WithdrawalReason } from "../../../src/privacy/privacyApi";
import { WITHDRAWAL_REASONS } from "../../../src/privacy/withdrawal";
import { useSession } from "../../../src/session/SessionProvider";

type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; data: DeletionBlockers };

/** C-74 confirmation: say what is lost (points, coupons), pick a reason, tick the acknowledgement, then re-verify. */
export default function WithdrawScreen() {
  const { t } = useT();
  const { token, end } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });
  const [reason, setReason] = useState<WithdrawalReason | undefined>(undefined);
  const [understood, setUnderstood] = useState(false);

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    getDeletionBlockers(token)
      .then((data) => {
        if (data.blocked) router.replace("/(shop)/account/withdraw-blocked");
        else setState({ status: "ready", data });
      })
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
      {state.status === "ready" ? (
        <>
          <GlassCard>
            <Txt variant="bodyLg">{t("mypage.withdraw.lossTitle")}</Txt>
            <Row label={t("mypage.withdraw.lostPoints")} value={`${state.data.pointsBalance.toLocaleString("en-US")}P`} />
            <Row label={t("mypage.withdraw.lostCoupons")} value={String(state.data.couponCount)} />
            <Row label={t("mypage.withdraw.lostPosts")} value={t("mypage.withdraw.hidden")} />
            <Txt variant="caption" dim>{t("mypage.withdraw.lossNote")}</Txt>
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("mypage.withdraw.reasonTitle")}</Txt>
            {WITHDRAWAL_REASONS.map((r) => (
              <Press
                key={r}
                onPress={() => setReason(r)}
                accessibilityRole="radio"
                accessibilityState={{ checked: reason === r }}
                accessibilityLabel={t(`mypage.withdraw.reason.${r}`)}
              >
                <Ionicons name={reason === r ? "radio-button-on" : "radio-button-off"} size={22} color={color.text} />
                <Txt>{t(`mypage.withdraw.reason.${r}`)}</Txt>
              </Press>
            ))}
          </GlassCard>
          <GlassCard>
            <Press
              onPress={() => setUnderstood((v) => !v)}
              accessibilityRole="checkbox"
              accessibilityState={{ checked: understood }}
              accessibilityLabel={t("mypage.withdraw.understand")}
            >
              <Ionicons name={understood ? "checkbox" : "square-outline"} size={22} color={color.text} />
              <Txt>{t("mypage.withdraw.understand")}</Txt>
            </Press>
          </GlassCard>
          <DeleteAccountSection token={token} onDeleted={end} reason={reason} enabled={understood} />
          <Button label={t("mypage.withdraw.keep")} kind="glass" onPress={() => router.back()} />
        </>
      ) : null}
    </Screen>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <Txt>
      {label}: {value}
    </Txt>
  );
}
