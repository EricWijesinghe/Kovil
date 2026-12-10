import { Failed, GlassCard, Screen, Txt, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { getSettlementStatement, type SettlementStatement } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { MoneyTabs } from "../../money/MoneyTabs";
import { MoneyListSkeleton, SettlementKpiSkeleton } from "../../money/MoneySkeleton";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { SettlementLines } from "../../money/SettlementLines";
import { nextSettlementOf } from "../../money/settlementLogic";
import { useAsyncData } from "../../money/useAsyncData";
import { isoDate } from "../../money/logic";
import { useSession } from "../../../session/SessionProvider";

/** Settlement (S-33, prototype s-settle): next payout, expected and completed for the last 30 days, per-order fee split. */
export default function SellerSettlementScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getSettlementStatement, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerSettlement.title")}</Txt>
      <MoneyTabs active="settlement" />
      {state.status === "loading" ? (
        <>
          <SettlementKpiSkeleton />
          <MoneyListSkeleton />
        </>
      ) : null}
      {state.status === "error" ? <Failed text={t("sellerSettlement.loadFailed")} retryLabel={t("sellerSettlement.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? <SettlementBody statement={state.data} /> : null}
    </Screen>
  );
}

function SettlementBody({ statement }: { statement: SettlementStatement }) {
  const { t } = useT();
  const next = nextSettlementOf(statement.lines);
  return (
    <SellerFadeIn>
      <View style={styles.kpis}>
        <GlassCard style={styles.kpi}>
          <Txt variant="caption" dim>{t("sellerSettlement.next")}</Txt>
          <Txt variant="bodyLg">{next ? formatKrw(next.amountKrw) : "—"}</Txt>
          <Txt variant="caption" dim>{next ? t("sellerSettlement.nextOn", { date: next.date, count: String(next.count) }) : t("sellerSettlement.nextNone")}</Txt>
        </GlassCard>
        <GlassCard style={styles.kpi}>
          <Txt variant="caption" dim>{t("sellerSettlement.expected")}</Txt>
          <Txt variant="bodyLg">{formatKrw(statement.expectedKrw)}</Txt>
          <Txt variant="caption" dim>{`${isoDate(statement.from)} – ${isoDate(statement.to)}`}</Txt>
        </GlassCard>
        <GlassCard style={styles.kpi}>
          <Txt variant="caption" dim>{t("sellerSettlement.completed")}</Txt>
          <Txt variant="bodyLg">{formatKrw(statement.completedKrw)}</Txt>
        </GlassCard>
      </View>
      <SettlementLines lines={statement.lines} />
      <Txt variant="caption" dim>{t("sellerSettlement.footnote")}</Txt>
    </SellerFadeIn>
  );
}

const styles = StyleSheet.create({
  kpis: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  kpi: { flexGrow: 1, flexBasis: 140, gap: space.xs },
});
