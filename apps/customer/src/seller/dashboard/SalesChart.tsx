import { Failed, GlassCard, Skeleton, Txt, color, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { barPercents, hasSales } from "./logic";

export type SalesChartState =
  | { status: "loading" }
  | { status: "error"; onRetry: () => void }
  | { status: "ready"; values: number[]; totalKrw: number };

const CHART_HEIGHT = 120;

/** Daily GMV bars for the selected range (prototype s-sales). Owns its loading, empty and error states. */
export function SalesChart({ state }: { state: SalesChartState }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerDash.sales.title")}</Txt>
      {state.status === "loading" ? <Skeleton height={CHART_HEIGHT} /> : null}
      {state.status === "error" ? (
        <Failed text={t("sellerDash.loadFailed")} retryLabel={t("sellerDash.retry")} onRetry={state.onRetry} />
      ) : null}
      {state.status === "ready" && !hasSales(state.values) ? (
        <Txt variant="caption" dim>{t("sellerDash.sales.empty")}</Txt>
      ) : null}
      {state.status === "ready" && hasSales(state.values) ? (
        <>
          <Txt variant="title">{formatKrw(state.totalKrw)}</Txt>
          <View
            style={styles.chart}
            accessibilityRole="image"
            accessibilityLabel={t("sellerDash.sales.aria", { total: formatKrw(state.totalKrw) })}
          >
            {barPercents(state.values).map((pct, i) => (
              <View key={i} style={[styles.bar, { height: (pct / 100) * CHART_HEIGHT }]} />
            ))}
          </View>
        </>
      ) : null}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  chart: { height: CHART_HEIGHT, flexDirection: "row", alignItems: "flex-end", gap: space.xs },
  bar: { flex: 1, backgroundColor: color.action.bg, borderTopLeftRadius: 2, borderTopRightRadius: 2 },
});
