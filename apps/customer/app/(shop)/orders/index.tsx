import { Badge, Button, Chip, Failed, LargeTitle, Press, Screen, Txt, color, formatKrw, radius, space, useScrollOffset, ListSkeleton } from "@kovil/ui";
import { Image } from "expo-image";
import { router, type Href } from "expo-router";
import { useEffect, useState } from "react";
import { ScrollView, StyleSheet, View } from "react-native";
import { listMyOrders } from "../../../src/api/commerce";
import type { OrderSummary } from "../../../src/api/commerceTypes";
import { ORDER_FILTERS, orderFilterParam, type OrderFilter } from "../../../src/orders/orderFilters";
import { orderRowActions, orderRowStatusKey, type OrderRowAction } from "../../../src/orders/listActions";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: OrderSummary[] };

const ACTION_LABEL: Record<OrderRowAction, string> = {
  cancel: "order.row.cancel",
  details: "order.row.details",
  track: "order.row.track",
  confirm: "order.row.confirm",
  problem: "order.row.problem",
  refundDetails: "order.row.refundDetails",
};

const actionHref = (action: OrderRowAction, id: string): Href => {
  switch (action) {
    case "problem":
      return { pathname: "/(shop)/returns/new", params: { orderId: id } };
    case "cancel":
    case "confirm":
      return { pathname: "/(shop)/orders/[id]", params: { id, action } };
    default:
      return { pathname: "/(shop)/orders/[id]", params: { id } };
  }
};

/** c-orders (C-67): status chips, rows with thumbnail and the actions for each status. First page only. */
export default function OrdersScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [filter, setFilter] = useState<OrderFilter>("ALL");
  const [state, setState] = useState<State>({ status: "loading" });
  const [reload, setReload] = useState(0);
  const { scrollY, onScroll } = useScrollOffset();

  useEffect(() => {
    if (!token) return;
    setState({ status: "loading" });
    listMyOrders(token, undefined, orderFilterParam(filter))
      .then((page) => setState({ status: "ready", items: page.items }))
      .catch(() => setState({ status: "error" }));
  }, [token, filter, reload]);

  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("order.list")}</LargeTitle>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} accessibilityRole="tablist" accessibilityLabel={t("order.filterLabel")} contentContainerStyle={{ gap: space.sm }}>
        {ORDER_FILTERS.map((key) => (
          <Chip key={key} label={t(`order.filter.${key}`)} selected={filter === key} onPress={() => setFilter(key)} />
        ))}
      </ScrollView>
      {state.status === "loading" ? <ListSkeleton /> : null}
      {state.status === "error" ? <Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={() => setReload((n) => n + 1)} /> : null}
      {state.status === "ready" && state.items.length === 0 ? (
        // Prototype v1.3 c-orders-empty: title, hint, then a black Start shopping action.
        <View style={{ alignItems: "center", gap: space.md, paddingVertical: space.xxl }}>
          <Txt variant="bodyLg">{t("order.empty")}</Txt>
          <Txt dim>{t("order.emptyHint")}</Txt>
          <Button label={t("order.startShopping")} onPress={() => router.replace("/(shop)/(tabs)/home")} />
        </View>
      ) : null}
      {state.status === "ready" ? state.items.map((o) => <OrderRow key={o.id} order={o} />) : null}
    </Screen>
  );
}

function OrderRow({ order: o }: { order: OrderSummary }) {
  const { t } = useT();
  const row = { status: o.status, preparing: o.preparing ?? false };
  const actions = orderRowActions(row);
  const extra = (o.itemCount ?? 0) - 1;
  const more = extra > 0 ? ` ${t("order.row.more", { count: extra })}` : "";
  return (
    <View style={styles.row}>
      <Press accessibilityRole="button" accessibilityLabel={t("order.openDetail", { orderNo: o.orderNo })}
        onPress={() => router.push({ pathname: "/(shop)/orders/[id]", params: { id: o.id } })}>
        <View style={{ flexDirection: "row", gap: space.md }}>
          {o.thumbnailUrl ? (
            <Image source={{ uri: o.thumbnailUrl }} style={styles.thumb} contentFit="cover" accessibilityIgnoresInvertColors />
          ) : (
            <View style={styles.thumb} />
          )}
          <View style={{ flex: 1, gap: 2 }}>
            <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
              <Badge label={t(orderRowStatusKey(row))} />
              <Txt variant="caption" dim>{o.createdAt.slice(0, 10)}</Txt>
            </View>
            {o.firstItemTitle ? <Txt numberOfLines={1}>{`${o.firstItemTitle}${more}`}</Txt> : null}
            <Txt variant="caption" dim>{`${o.orderNo} · ${formatKrw(o.totalKrw)}`}</Txt>
          </View>
        </View>
      </Press>
      <View style={{ flexDirection: "row", gap: space.sm }}>
        {actions.map((a) => (
          <View key={a} style={{ flex: 1 }}>
            <Button label={t(ACTION_LABEL[a])} kind={a === "confirm" ? "primary" : "glass"} onPress={() => router.push(actionHref(a, o.id))} />
          </View>
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { gap: space.sm, paddingVertical: space.md, borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: color.line },
  thumb: { width: 64, height: 80, borderRadius: radius.sm, backgroundColor: color.light.paper },
});
