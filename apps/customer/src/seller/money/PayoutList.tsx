import { Badge, Empty, GlassCard, Txt, color, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { Payout, PayoutStatus } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { isoDate } from "./logic";

const TONE: Record<PayoutStatus, string> = {
  PROPOSED: color.text,
  APPROVED: color.warning.bg,
  SENT: color.success,
  FAILED: color.danger,
  REJECTED: color.danger,
};

/** Payout history, newest first as the server returns it. Status is text plus colour, never colour alone. */
export function PayoutList({ payouts }: { payouts: Payout[] }) {
  const { t } = useT();
  if (payouts.length === 0) return <Empty text={t("sellerMoney.payouts.empty")} />;
  return (
    <GlassCard>
      <Txt variant="bodyLg" style={styles.heading}>{t("sellerMoney.payouts.title")}</Txt>
      {payouts.map((p) => (
        <View key={p.id} style={styles.row} accessibilityLabel={`${formatKrw(p.amountKrw)} ${t(`sellerMoney.payoutStatus.${p.status}`)}`}>
          <View style={styles.meta}>
            <Txt>{formatKrw(p.amountKrw)}</Txt>
            <Txt variant="caption" dim>{isoDate(p.decidedAt ?? p.proposedAt)}</Txt>
          </View>
          <Badge label={t(`sellerMoney.payoutStatus.${p.status}`)} tone={TONE[p.status]} />
        </View>
      ))}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  heading: { fontWeight: "700", marginBottom: space.sm },
  row: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", paddingVertical: space.sm, gap: space.md },
  meta: { gap: space.xs, flex: 1 },
});
