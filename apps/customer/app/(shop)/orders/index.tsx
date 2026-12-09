import { Badge, Button, Chip, Empty, Failed, GlassCard, LargeTitle, Press, Screen, Txt, formatKrw, space, useScrollOffset, ListSkeleton } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listMyOrders } from "../../../src/api/commerce";
import type { OrderSummary } from "../../../src/api/commerceTypes";
import { USE_MOCK } from "../../../src/api/config";
import { useT } from "../../../src/i18n";
import { ORDER_FILTERS, orderFilterParam, type OrderFilter } from "../../../src/orders/status";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: OrderSummary[] };

const isOrderFilter = (value: string | undefined): value is OrderFilter =>
  (ORDER_FILTERS as readonly string[]).includes(value ?? "");

/** Buyer order list with status chips (C-67). The filter is applied server-side; `?status=` preselects a chip. */
export default function OrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
  const params = useLocalSearchParams<{ status?: string }>();
  const [filter, setFilter] = useState<OrderFilter>(isOrderFilter(params.status) ? params.status : "ALL");
  const [state, setState] = useState<State>({ status: "loading" });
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
  }, [token, filter]);

  const chips = (
    <View accessibilityRole="tablist" style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
      {ORDER_FILTERS.map((f) => (
        <Chip key={f} label={t(`order.filter.${f.toLowerCase()}`)} selected={filter === f} onPress={() => setFilter(f)} />
      ))}
    </View>
  );

  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => setState({ status: "loading" })} /></Screen>;
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("order.list")}</LargeTitle>
      {chips}
      {state.status === "loading" ? <ListSkeleton /> : null}
      {state.status === "ready" && state.items.length === 0 ? (
        filter === "ALL" ? (
          <>
            <Empty icon="orders" text={t("order.empty")} />
            <Txt dim>{t("order.emptyHint")}</Txt>
            <Button label={t("order.startShopping")} onPress={() => router.replace("/(shop)/(tabs)")} />
          </>
        ) : (
          <Empty icon="orders" text={t("order.emptyFiltered")} />
        )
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
