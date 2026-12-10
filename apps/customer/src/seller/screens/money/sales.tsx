import { Chip, Empty, Failed, GlassCard, Screen, Skeleton, Txt, color, formatKrw, space } from "@kovil/ui";
import { useCallback, useState } from "react";
import { StyleSheet, View } from "react-native";
import { getSellerKpis } from "../../dashboard/dashboardApi";
import { seoulToday } from "../../dashboard/loadDashboard";
import { barPercents } from "../../dashboard/logic";
import { SALES_GRANULARITIES, bucketLabel, salesFetchFrom, summarizeSales, type SalesGranularity, type SalesSummary } from "../../sales/salesLogic";
import { useT } from "../../../i18n";
import { MoneyTabs } from "../../money/MoneyTabs";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

const CHART_HEIGHT = 160;

/** Sales graph (S-32, prototype s-sales): day, week or month buckets, payment amount before coupon and point discounts. */
export default function SellerSalesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [granularity, setGranularity] = useState<SalesGranularity>("day");
  const load = useCallback(
    (tk: string): Promise<SalesSummary> => {
      const today = seoulToday();
      return getSellerKpis(tk, salesFetchFrom(granularity, today), today).then((kpis) =>
        summarizeSales(kpis.daily, granularity, today),
      );
    },
    [granularity],
  );
  const { state, reload } = useAsyncData(load, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerSales.title")}</Txt>
      <MoneyTabs active="sales" />
      <View style={styles.row}>
        {SALES_GRANULARITIES.map((g) => (
          <Chip key={g} label={t(`sellerSales.granularity.${g}`)} selected={granularity === g} onPress={() => setGranularity(g)} />
        ))}
      </View>
      {state.status === "loading" ? <Skeleton height={CHART_HEIGHT} /> : null}
      {state.status === "error" ? <Failed text={t("sellerSales.loadFailed")} retryLabel={t("sellerSales.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <SellerFadeIn>
          <View style={styles.kpis}>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSales.kpi.gmv")}</Txt>
              <Txt variant="bodyLg">{formatKrw(state.data.gmvKrw)}</Txt>
              <Txt variant="caption" dim>
                {state.data.gmvDeltaPct === null ? t("sellerSales.kpi.noComparison") : t("sellerSales.kpi.vsPrevious", { pct: `${state.data.gmvDeltaPct > 0 ? "+" : ""}${state.data.gmvDeltaPct}` })}
              </Txt>
            </GlassCard>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSales.kpi.orders")}</Txt>
              <Txt variant="bodyLg">{String(state.data.orders)}</Txt>
            </GlassCard>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSales.kpi.averageOrder")}</Txt>
              <Txt variant="bodyLg">{state.data.averageOrderKrw === null ? "—" : formatKrw(state.data.averageOrderKrw)}</Txt>
            </GlassCard>
          </View>
          <Chart summary={state.data} granularity={granularity} emptyText={t("sellerSales.empty")} title={t("sellerSales.chart.title")} />
        </SellerFadeIn>
      ) : null}
    </Screen>
  );
}

function Chart({ summary, granularity, emptyText, title }: { summary: SalesSummary; granularity: SalesGranularity; emptyText: string; title: string }) {
  const { t } = useT();
  const values = summary.buckets.map((b) => b.gmvKrw);
  const hasSales = values.some((v) => v > 0);
  return (
    <GlassCard>
      <Txt variant="bodyLg">{title}</Txt>
      {hasSales ? (
        <>
          <View style={styles.chart} accessibilityRole="image" accessibilityLabel={t("sellerSales.chart.aria", { total: formatKrw(summary.gmvKrw) })}>
            {barPercents(values).map((pct, i) => (
              <View key={summary.buckets[i]?.start} style={styles.barCell}>
                <View style={[styles.bar, { height: (pct / 100) * CHART_HEIGHT }]} />
              </View>
            ))}
          </View>
          <View style={styles.labels}>
            {summary.buckets.map((b) => (
              <Txt key={b.start} variant="caption" dim style={styles.label}>{bucketLabel(granularity, b.start)}</Txt>
            ))}
          </View>
        </>
      ) : (
        <Empty text={emptyText} />
      )}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  kpis: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  kpi: { flexGrow: 1, flexBasis: 140, gap: space.xs },
  chart: { height: CHART_HEIGHT, flexDirection: "row", alignItems: "flex-end", gap: space.xs, marginTop: space.sm },
  barCell: { flex: 1, justifyContent: "flex-end" },
  bar: { backgroundColor: color.action.bg, borderTopStartRadius: 2, borderTopEndRadius: 2 },
  labels: { flexDirection: "row", gap: space.xs, marginTop: space.xs },
  label: { flex: 1, textAlign: "center" },
});
