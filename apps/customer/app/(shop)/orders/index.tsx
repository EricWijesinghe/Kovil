import { Badge, Button, Chip, Empty, Failed, GlassCard, LargeTitle, Press, Screen, Txt, formatKrw, space, useScrollOffset, ListSkeleton } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listMyOrders } from "../../../src/api/commerce";
import type { OrderSummary } from "../../../src/api/commerceTypes";
import { USE_MOCK } from "../../../src/api/config";
import { ORDER_FILTERS, orderFilterParam, type OrderFilter } from "../../../src/orders/orderFilters";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: OrderSummary[] };

/** Buyer order list with status chips, first page (cursor paging is a follow-up). */
export default function OrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [filter, setFilter] = useState<OrderFilter>("ALL");
  const [state, setState] = useState<State>({ status: "loading" });
  const [reload, setReload] = useState(0);
  const { scrollY, onScroll } = useScrollOffset();

  useEffect(() => {
    if (!token) return;
    if (USE_MOCK) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listMyOrders(token, undefined, orderFilterParam(filter))
      .then((page) => setState({ status: "ready", items: page.items }))
      .catch(() => setState({ status: "error" }));
  }, [token, filter, reload]);

  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("order.list")}</LargeTitle>
      <View accessibilityRole="tablist" accessibilityLabel={t("order.filterLabel")} style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {ORDER_FILTERS.map((key) => (
          <Chip key={key} label={t(`order.filter.${key}`)} selected={filter === key} onPress={() => setFilter(key)} />
        ))}
      </View>
      {state.status === "loading" ? <ListSkeleton /> : null}
      {state.status === "error" ? <Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => setReload((n) => n + 1)} /> : null}
      {state.status === "ready" && state.items.length === 0 ? (
        <>
          <Empty icon="orders" text={t("order.empty")} />
          <Txt variant="caption" dim>{t("order.firstOrderHint")}</Txt>
          <Button label={t("order.startShopping")} onPress={() => router.push("/(shop)/(tabs)")} />
        </>
      ) : null}
      {state.status === "ready" ? state.items.map((o) => (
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
      )) : null}
    </Screen>
  );
}
