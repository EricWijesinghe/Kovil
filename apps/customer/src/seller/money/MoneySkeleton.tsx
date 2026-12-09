import { GlassCard, ListSkeleton, Skeleton, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";

const BALANCE_DETAIL_CELLS = 3;
const SETTLEMENT_LINE_ROWS = 3;

/** Placeholder with the footprint of BalanceCard: headline amount plus the detail grid. */
export function BalanceSkeleton() {
  return (
    <GlassCard strong>
      <Skeleton width={96} height={12} />
      <Skeleton width="60%" height={28} style={styles.gap} />
      <View style={styles.grid}>
        {Array.from({ length: BALANCE_DETAIL_CELLS }, (_, i) => (
          <View key={i} style={styles.cell}>
            <Skeleton width="50%" height={10} />
            <Skeleton width="70%" height={16} />
          </View>
        ))}
      </View>
    </GlassCard>
  );
}

/** Placeholder for the payout history and settlement lines (glass rows). */
export function MoneyListSkeleton() {
  return <ListSkeleton rows={SETTLEMENT_LINE_ROWS} />;
}

/** Placeholder for the settlement KPI pair (expected and completed). */
export function SettlementKpiSkeleton() {
  return (
    <View style={styles.kpis}>
      {[0, 1].map((i) => (
        <GlassCard key={i} style={styles.kpi}>
          <Skeleton width="60%" height={10} />
          <Skeleton width="80%" height={18} />
        </GlassCard>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  gap: { marginTop: space.xs },
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md, marginTop: space.sm },
  cell: { width: "45%", gap: space.xs },
  kpis: { flexDirection: "row", gap: space.md },
  kpi: { flex: 1, gap: space.xs },
});
