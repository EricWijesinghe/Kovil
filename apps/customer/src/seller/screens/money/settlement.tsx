import { Failed, GlassCard, Loading, Screen, Txt, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { getSettlementStatement } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { SettlementLines } from "../../money/SettlementLines";
import { useAsyncData } from "../../money/useAsyncData";
import { useSession } from "../../../session/SessionProvider";

/** Expected vs completed settlement for the last 30 days, with per-order fee split. */
export default function SellerSettlementScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getSettlementStatement, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerSettlement.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("sellerSettlement.loadFailed")} retryLabel={t("sellerSettlement.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <>
          <View style={styles.kpis}>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSettlement.expected")}</Txt>
              <Txt variant="bodyLg">{formatKrw(state.data.expectedKrw)}</Txt>
            </GlassCard>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSettlement.completed")}</Txt>
              <Txt variant="bodyLg">{formatKrw(state.data.completedKrw)}</Txt>
            </GlassCard>
          </View>
          <SettlementLines lines={state.data.lines} />
        </>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  kpis: { flexDirection: "row", gap: space.md },
  kpi: { flex: 1, gap: space.xs },
});
