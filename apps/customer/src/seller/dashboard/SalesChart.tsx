import { Button, Failed, GlassCard, Skeleton, Txt, color, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { barPercents, bucketLabel, bucketSeries, GRAINS, hasSales, tickIndexes, type DayValue, type Grain } from "./logic";

export type SalesChartState =
  | { status: "loading" }
  | { status: "error"; onRetry: () => void }
  | { status: "ready"; daily: DayValue[]; totalKrw: number; orders: number };

const CHART_HEIGHT = 120;

/** Sales graph for the selected range (prototype s-sales): day, week or month buckets with axis labels. */
export function SalesChart({ state, grain, onGrainChange }: { state: SalesChartState; grain: Grain; onGrainChange: (g: Grain) => void }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerDash.sales.title")}</Txt>
      <View style={styles.grains}>
        {GRAINS.map((g) => (
          <Button key={g} label={t(`sellerDash.sales.grain.${g}`)} kind={g === grain ? "primary" : "glass"} onPress={() => onGrainChange(g)} />
        ))}
      </View>
      {state.status === "loading" ? <Skeleton height={CHART_HEIGHT} /> : null}
      {state.status === "error" ? (
        <Failed text={t("sellerDash.loadFailed")} retryLabel={t("sellerDash.retry")} onRetry={state.onRetry} />
      ) : null}
      {state.status === "ready" && !hasSales(state.daily.map((p) => p.value)) ? (
        <Txt variant="caption" dim>{t("sellerDash.sales.empty")}</Txt>
      ) : null}
      {state.status === "ready" && hasSales(state.daily.map((p) => p.value)) ? <Bars state={state} grain={grain} /> : null}
    </GlassCard>
  );
}

function Bars({ state, grain }: { state: Extract<SalesChartState, { status: "ready" }>; grain: Grain }) {
  const { t } = useT();
  const buckets = bucketSeries(state.daily, grain);
  const pcts = barPercents(buckets.map((b) => b.value));
  const ticks = new Set(tickIndexes(buckets.length));
  return (
    <>
      <Txt variant="title">{formatKrw(state.totalKrw)}</Txt>
      <Txt variant="caption" dim>{t("sellerDash.sales.note")}</Txt>
      <Txt variant="caption" dim>{t("sellerDash.sales.orders", { count: state.orders })}</Txt>
      <View
        style={styles.chart}
        accessibilityRole="image"
        accessibilityLabel={t("sellerDash.sales.aria", { total: formatKrw(state.totalKrw) })}
      >
        {buckets.map((b, i) => (
          <View key={b.start} style={styles.column}>
            <View style={[styles.bar, { height: ((pcts[i] ?? 0) / 100) * CHART_HEIGHT }]} />
          </View>
        ))}
      </View>
      <View style={styles.axis}>
        {buckets.map((b, i) => (
          <Txt key={b.start} variant="caption" dim style={styles.tick}>
            {ticks.has(i) ? bucketLabel(b.start, grain) : ""}
          </Txt>
        ))}
      </View>
    </>
  );
}

const styles = StyleSheet.create({
  grains: { flexDirection: "row", gap: space.sm },
  chart: { height: CHART_HEIGHT, flexDirection: "row", alignItems: "flex-end", gap: space.xs },
  column: { flex: 1, height: CHART_HEIGHT, justifyContent: "flex-end" },
  bar: { width: "100%", backgroundColor: color.action.bg, borderTopStartRadius: 2, borderTopEndRadius: 2 },
  axis: { flexDirection: "row", gap: space.xs },
  tick: { flex: 1, textAlign: "center" },
});
