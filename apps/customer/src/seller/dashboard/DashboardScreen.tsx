import { Button, GlassCard, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { useAsyncData, type AsyncState } from "../money/useAsyncData";
import { getPenaltyStatus } from "../penalties/penaltiesApi";
import { WarningAlert } from "../penalties/WarningAlert";
import { KpiGrid } from "./KpiGrid";
import { SalesChart, type SalesChartState } from "./SalesChart";
import { ShipQueue } from "./ShipQueue";
import { TodayTiles } from "./TodayTiles";
import { loadDashboard, type DashboardData } from "./loadDashboard";
import { RANGE_DAYS, type RangeDays } from "./logic";

/** Seller dashboard: KPI cards with 7/30-day sparklines, ship queue, and low-stock alerts (F09-03). */
export default function SellerDashboardScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [days, setDays] = useState<RangeDays>(7);
  const fetcher = useMemo(() => (tok: string) => loadDashboard(tok, days), [days]);
  const { state, reload } = useAsyncData(fetcher, token);
  const penalty = useAsyncData(getPenaltyStatus, token);

  return (
    <Screen>
      <Txt variant="title">{t("sellerDash.title")}</Txt>
      <View style={styles.range}>
        {RANGE_DAYS.map((d) => (
          <Button key={d} label={t("sellerDash.range", { days: d })} kind={d === days ? "primary" : "glass"} onPress={() => setDays(d)} />
        ))}
      </View>
      {penalty.state.status === "ready" ? <WarningAlert status={penalty.state.data} /> : null}
      <SalesChart state={salesState(state, reload)} />
      {state.status === "ready" ? (
        <>
          <Txt variant="bodyLg">{t("sellerDash.today.title")}</Txt>
          <TodayTiles
            orders={state.data.orders}
            questions={state.data.totals.unansweredQuestions}
            lowStock={state.data.lowStock.length}
          />
          <KpiGrid totals={state.data.totals} spark={state.data.spark} />
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerDash.ship.title")}</Txt>
            <ShipQueue orders={state.data.orders} onChanged={reload} />
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerDash.stock.title")}</Txt>
            {state.data.lowStock.length === 0 ? <Txt variant="caption" dim>{t("sellerDash.stock.none")}</Txt> : null}
            {state.data.lowStock.map((row) => (
              <Txt key={row.variantId} variant="body" tone={row.stock === 0 ? color.danger : undefined}>
                {`${row.title} · ${row.size} / ${row.color}: ${row.stock}`}
              </Txt>
            ))}
          </GlassCard>
        </>
      ) : null}
      <Button label={t("sellerDash.openMoney")} kind="glass" onPress={() => router.push("/(seller)/money")} />
      <Button label={t("sellerDash.openQna")} kind="glass" onPress={() => router.push("/(seller)/qna")} />
      <Button label={t("sellerChat.listTitle")} kind="glass" onPress={() => router.push("/(seller)/chat")} />
      <Button label={t("sellerOps.returns.title")} kind="glass" onPress={() => router.push("/(seller)/returns")} />
    </Screen>
  );
}

/** Sales chart reads the same daily GMV series as the KPI sparkline; one request set serves both. */
function salesState(state: AsyncState<DashboardData>, reload: () => void): SalesChartState {
  if (state.status === "error") return { status: "error", onRetry: reload };
  if (state.status === "loading") return { status: "loading" };
  return { status: "ready", values: state.data.spark.gmv, totalKrw: state.data.totals.gmvKrw };
}

const styles = StyleSheet.create({ range: { flexDirection: "row", gap: space.sm } });
