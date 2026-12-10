import { Badge, Button, Failed, GlassCard, LargeTitle, Press, Screen, Txt, formatKrw, space, useScrollOffset, ListSkeleton } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listMyOrders } from "../../../src/api/commerce";
import type { OrderSummary } from "../../../src/api/commerceTypes";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: OrderSummary[] };

/** Buyer order list, first page (cursor paging is a follow-up). */
export default function OrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const { scrollY, onScroll } = useScrollOffset();

  useEffect(() => {
    if (!token) return;
    listMyOrders(token)
      .then((page) => setState({ status: "ready", items: page.items }))
      .catch(() => setState({ status: "error" }));
  }, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => setState({ status: "loading" })} /></Screen>;
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("order.list")}</LargeTitle>
      {state.items.length === 0 ? (
        // Prototype v1.3 c-orders-empty: title, hint, then a black Start shopping action.
        <View style={{ alignItems: "center", gap: space.md, paddingVertical: space.xxl }}>
          <Txt variant="bodyLg">{t("order.empty")}</Txt>
          <Txt dim>{t("order.emptyHint")}</Txt>
          <Button label={t("order.startShopping")} onPress={() => router.replace("/(shop)/(tabs)")} />
        </View>
      ) : null}
      {state.items.map((o) => (
        <Press key={o.id} accessibilityRole="button" accessibilityLabel={t("order.openDetail", { orderNo: o.orderNo })}
          onPress={() => router.push({ pathname: "/(shop)/orders/[id]", params: { id: o.id } })}>
          <GlassCard>
            <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginBottom: space.xs }}>
              <Txt>{o.orderNo}</Txt>
              <Badge label={t(`order.status.${o.status}`)} />
            </View>
            <Txt variant="caption" dim>{o.createdAt.slice(0, 10)} · {formatKrw(o.totalKrw)}</Txt>
          </GlassCard>
        </Press>
      ))}
    </Screen>
  );
}
