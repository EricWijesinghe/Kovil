import { GlassCard, Price, Txt, color, formatKrw, space } from "@kovil/ui";
import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { sparklineUri } from "./logic";

export interface KpiTotals {
  gmvKrw: number;
  orders: number;
  conversionRate: number | null;
  pendingPayoutKrw: number;
  sentPayoutKrw: number;
  unansweredQuestions: number;
  unansweredHasMore: boolean;
  adSpendKrw: number;
}

/** Headline totals for the selected range. Ad spend is the lifetime total across the seller's campaigns. */
export function KpiGrid({ totals, spark }: { totals: KpiTotals; spark: { orders: number[]; gmv: number[] } }) {
  const { t } = useT();
  const conversion = totals.conversionRate === null ? "-" : `${(totals.conversionRate * 100).toFixed(1)}%`;
  const questions = `${totals.unansweredQuestions}${totals.unansweredHasMore ? "+" : ""}`;
  return (
    <View style={styles.grid}>
      <GlassCard strong style={styles.cell}>
        <Txt variant="caption" dim>{t("sellerDash.kpi.gmv")}</Txt>
        <Price krw={totals.gmvKrw} />
        <Image source={{ uri: sparklineUri(spark.gmv, color.text) }} style={styles.spark} contentFit="contain" accessibilityLabel={t("sellerDash.kpi.gmv")} />
      </GlassCard>
      <GlassCard style={styles.cell}>
        <Txt variant="caption" dim>{t("sellerDash.kpi.orders")}</Txt>
        <Txt variant="title">{String(totals.orders)}</Txt>
        <Image source={{ uri: sparklineUri(spark.orders, color.text) }} style={styles.spark} contentFit="contain" accessibilityLabel={t("sellerDash.kpi.orders")} />
      </GlassCard>
      <GlassCard style={styles.cell}>
        <Txt variant="caption" dim>{t("sellerDash.kpi.conversion")}</Txt>
        <Txt variant="title">{conversion}</Txt>
      </GlassCard>
      <GlassCard style={styles.cell}>
        <Txt variant="caption" dim>{t("sellerDash.kpi.payoutPending")}</Txt>
        <Txt variant="bodyLg" accessibilityLabel={`${t("sellerDash.kpi.payoutPending")} ${formatKrw(totals.pendingPayoutKrw)}`}>
          {formatKrw(totals.pendingPayoutKrw)}
        </Txt>
        <Txt variant="caption" dim>{`${t("sellerDash.kpi.payoutSent")} ${formatKrw(totals.sentPayoutKrw)}`}</Txt>
      </GlassCard>
      <GlassCard style={styles.cell}>
        <Txt variant="caption" dim>{t("sellerDash.kpi.adSpend")}</Txt>
        <Txt variant="bodyLg" accessibilityLabel={`${t("sellerDash.kpi.adSpend")} ${formatKrw(totals.adSpendKrw)}`}>
          {formatKrw(totals.adSpendKrw)}
        </Txt>
      </GlassCard>
      <GlassCard style={styles.cell}>
        <Txt variant="caption" dim>{t("sellerDash.kpi.questions")}</Txt>
        <Txt variant="title">{questions}</Txt>
      </GlassCard>
    </View>
  );
}

const styles = StyleSheet.create({
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  cell: { width: "47%", gap: space.xs },
  spark: { width: "100%", height: 48 },
});
