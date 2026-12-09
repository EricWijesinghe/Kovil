import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { listMyOrders } from "../../../src/api/commerce";
import type { OrderSummary } from "../../../src/api/commerceTypes";
import { useT } from "../../../src/i18n";
import { getDeletionBlockers, type DeletionBlockers } from "../../../src/privacy/privacyApi";
import { inProgressOrders } from "../../../src/privacy/withdrawal";
import { useSession } from "../../../src/session/SessionProvider";

type LoadState =
  | { status: "loading" }
  | { status: "error" }
  | { status: "blocked"; blockers: DeletionBlockers; orders: OrderSummary[] };

/** C-74: deletion is refused while orders or claims are open. Lists the orders that block it. */
export default function WithdrawBlockedScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    Promise.all([getDeletionBlockers(token), listMyOrders(token)])
      .then(([blockers, page]) => {
        if (blockers.blocked) setState({ status: "blocked", blockers, orders: inProgressOrders(page.items) });
        else router.replace("/(shop)/account/withdraw");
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
      {state.status === "blocked" ? (
        <>
          <GlassCard>
            <Txt variant="bodyLg">{t("mypage.withdraw.blockedTitle")}</Txt>
            <Txt variant="caption" dim>{t("mypage.withdraw.blockedHint")}</Txt>
          </GlassCard>
          {state.orders.map((o) => (
            <GlassCard key={o.id}>
              <Txt variant="bodyLg">{o.orderNo}</Txt>
              <Txt variant="caption" dim>{t(`mypage.withdraw.orderStatus.${o.status}`)} · {o.createdAt.slice(0, 10)}</Txt>
            </GlassCard>
          ))}
          {state.blockers.openOrders > state.orders.length ? (
            <Txt variant="caption" dim>{t("mypage.withdraw.moreOrders", { count: state.blockers.openOrders - state.orders.length })}</Txt>
          ) : null}
          {state.blockers.openClaims > 0 ? (
            <Txt>{t("mypage.withdraw.blockedClaims", { count: state.blockers.openClaims })}</Txt>
          ) : null}
          <Button label={t("mypage.withdraw.viewOrders")} onPress={() => router.push("/(shop)/orders")} />
        </>
      ) : null}
    </Screen>
  );
}
