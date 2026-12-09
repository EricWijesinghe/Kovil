import { Button, Failed, GlassCard, Screen, Txt, formatKrw, space } from "@kovil/ui";
import { useState } from "react";
import { Share, StyleSheet, View } from "react-native";
import { getSettlementStatement, getSettlementStatementCsv } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { MoneyListSkeleton, SettlementKpiSkeleton } from "../../money/MoneySkeleton";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { SettlementLines } from "../../money/SettlementLines";
import { useAsyncData } from "../../money/useAsyncData";
import { isoDate } from "../../money/logic";
import { nextReleaseAt } from "../../money/settlementLogic";
import { useSession } from "../../../session/SessionProvider";

/** Expected, completed and next settlement date for the last 30 days, with per-order fee split and notes. */
export default function SellerSettlementScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getSettlementStatement, token);
  const [downloadFailed, setDownloadFailed] = useState(false);
  const download = () => {
    setDownloadFailed(false);
    getSettlementStatementCsv(token)
      .then((csv) => Share.share({ message: csv, title: t("sellerSettlement.download") }))
      .catch(() => setDownloadFailed(true));
  };
  const next = state.status === "ready" ? nextReleaseAt(state.data.lines) : null;
  return (
    <Screen>
      <Txt variant="title">{t("sellerSettlement.title")}</Txt>
      {state.status === "loading" ? (
        <>
          <SettlementKpiSkeleton />
          <MoneyListSkeleton />
        </>
      ) : null}
      {state.status === "error" ? <Failed text={t("sellerSettlement.loadFailed")} retryLabel={t("sellerSettlement.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <SellerFadeIn>
          <View style={styles.kpis}>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSettlement.expected")}</Txt>
              <Txt variant="bodyLg">{formatKrw(state.data.expectedKrw)}</Txt>
            </GlassCard>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSettlement.completed")}</Txt>
              <Txt variant="bodyLg">{formatKrw(state.data.completedKrw)}</Txt>
            </GlassCard>
            <GlassCard style={styles.kpi}>
              <Txt variant="caption" dim>{t("sellerSettlement.nextRelease")}</Txt>
              <Txt variant="bodyLg">{next ? isoDate(next) : t("sellerSettlement.none")}</Txt>
            </GlassCard>
          </View>
          <GlassCard style={styles.notes}>
            <Txt variant="bodyLg">{t("sellerSettlement.notes.title")}</Txt>
            <Txt variant="caption" dim>{t("sellerSettlement.notes.weekly")}</Txt>
            <Txt variant="caption" dim>{t("sellerSettlement.notes.basis")}</Txt>
            <Txt variant="caption" dim>{t("sellerSettlement.notes.covered")}</Txt>
          </GlassCard>
          <Button label={t("sellerSettlement.download")} kind="glass" icon="download-outline" onPress={download} />
          {downloadFailed ? <Txt variant="caption" dim>{t("sellerSettlement.downloadFailed")}</Txt> : null}
          <SettlementLines lines={state.data.lines} />
        </SellerFadeIn>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  kpis: { flexDirection: "row", gap: space.md },
  kpi: { flex: 1, gap: space.xs },
  notes: { gap: space.xs },
});
