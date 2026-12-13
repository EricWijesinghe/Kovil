import { Chip, Empty, Failed, GlassCard, Screen, Txt, ListSkeleton, color, formatKrw, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { ScrollView, View } from "react-native";
import { getPointsBalance, listPointsHistory, type PointsBalance, type PointsHistoryItem } from "../../../src/api/points";
import { MIN_USE_POINTS } from "../../../src/checkout/pointsMath";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { EARN_RATES, POINTS_FILTERS, filterHistory, historyLabelKey, type PointsFilter } from "../../../src/points/pointsModel";

type State =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; balance: PointsBalance; history: PointsHistoryItem[] };

/**
 * c-points (C-68): balance, 30-day expiry line, earn table, All/Earned/Used/Expired history.
 * Tier, purchase-accrual %, spend cap and daily check-in are not in any company file, so they are not shown.
 */
export default function PointsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [filter, setFilter] = useState<PointsFilter>("ALL");

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    Promise.all([getPointsBalance(token), listPointsHistory(token)])
      .then(([balance, history]) => setState({ status: "ready", balance, history }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("points.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const { balance: b, history } = state;
  const rows = filterHistory(history, filter);
  const earnRows = [
    { key: "review", label: t("points.earnTable.review"), points: EARN_RATES.review },
    { key: "photoReview", label: t("points.earnTable.photoReview"), points: EARN_RATES.photoReview },
    { key: "ootd", label: t("points.earnTable.ootd"), points: EARN_RATES.ootd },
    { key: "comment", label: t("points.earnTable.comment"), points: EARN_RATES.comment },
  ];
  return (
    <Screen>
      <Txt variant="bodyLg" accessibilityRole="header" style={{ textAlign: "center", fontSize: 17, fontWeight: "700" }}>{t("points.title")}</Txt>
      <View style={{ gap: 4 }}>
        <Txt variant="caption" dim>{t("points.available")}</Txt>
        <Txt variant="title">{t("points.amount", { points: b.balance.toLocaleString("en-US") })}</Txt>
        <Txt variant="caption" dim>{t("points.worth", { amount: formatKrw(b.balance), min: MIN_USE_POINTS.toLocaleString("en-US") })}</Txt>
      </View>
      {b.expiringWithin30Days > 0 ? (
        <Txt variant="caption" tone={color.danger}>
          {t("points.expiring30", {
            points: b.expiringWithin30Days.toLocaleString("en-US"),
            date: b.expiringFirstAt ? new Date(b.expiringFirstAt).toLocaleDateString(undefined, { month: "short", day: "numeric" }) : "",
          })}
        </Txt>
      ) : null}
      <Txt variant="caption" dim>{t("points.earnTable.title")}</Txt>
      <GlassCard>
        {earnRows.map((row) => (
          <Txt key={row.key}>{row.label} · {t("points.earnTable.amount", { points: row.points.toLocaleString() })}</Txt>
        ))}
      </GlassCard>
      <Txt variant="caption" dim>{t("points.historyTitle")}</Txt>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} accessibilityRole="tablist" contentContainerStyle={{ gap: space.sm }}>
        {POINTS_FILTERS.map((f) => (
          <Chip key={f} label={t(`points.filter.${f}`)} selected={filter === f} onPress={() => setFilter(f)} />
        ))}
      </ScrollView>
      {rows.length === 0 ? <Empty text={t("points.empty")} /> : null}
      {rows.map((item) => (
        <GlassCard key={item.id}>
          <View style={{ flexDirection: "row", justifyContent: "space-between" }}>
            <View>
              <Txt>{t(historyLabelKey(item.kind))}</Txt>
              <Txt variant="caption" dim>{item.createdAt.slice(0, 10)}</Txt>
            </View>
            <Txt tone={item.points > 0 ? color.brand.onBg : color.danger}>
              {`${item.points > 0 ? "+" : "−"}${Math.abs(item.points).toLocaleString("en-US")}P`}
            </Txt>
          </View>
        </GlassCard>
      ))}
    </Screen>
  );
}
