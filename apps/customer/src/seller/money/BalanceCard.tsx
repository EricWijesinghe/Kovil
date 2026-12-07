import { GlassCard, Price, Txt, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { SellerBalance } from "../../api/sellerMoney";
import { useT } from "../../i18n";

const DETAIL_KEYS = ["reservedKrw", "pendingKrw", "paidOutKrw"] as const;

/** Settlement balance in KRW. Available is the headline; reserved, pending and paid-out are detail. */
export function BalanceCard({ balance }: { balance: SellerBalance }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("sellerMoney.balance.available")}</Txt>
      <Price krw={balance.availableKrw} />
      <View style={styles.grid}>
        {DETAIL_KEYS.map((key) => (
          <View key={key} style={styles.cell}>
            <Txt variant="caption" dim>{t(`sellerMoney.balance.${key}`)}</Txt>
            <Txt variant="bodyLg" accessibilityLabel={`${t(`sellerMoney.balance.${key}`)} ${formatKrw(balance[key])}`}>
              {formatKrw(balance[key])}
            </Txt>
          </View>
        ))}
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md, marginTop: space.sm },
  cell: { width: "45%", gap: space.xs },
});
