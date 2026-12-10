import { Empty, GlassCard, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { FeeNotice } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { isoDate } from "../money/logic";
import { rateLabel } from "../money/settlementLogic";
import { feeChange } from "./noticeLogic";

/** Commission and payment fee changes, newest effective date first. Increases state the old-rate rule (S-34). */
export function FeeNoticeList({ notices }: { notices: FeeNotice[] }) {
  const { t } = useT();
  if (notices.length === 0) return <Empty text={t("sellerNotices.fee.empty")} />;
  return (
    <GlassCard>
      {notices.map((n) => {
        const change = feeChange(n);
        const target = n.kind === "SALES" ? (n.categoryName ?? t("sellerNotices.fee.allCategories")) : t(`sellerNotices.fee.method.${n.method ?? "OVERSEAS_CARD"}`);
        const before = rateLabel(n.previousRateBp ?? n.rateBp);
        const after = rateLabel(n.rateBp);
        const date = isoDate(n.effectiveFrom);
        return (
          <View key={`${n.kind}-${n.categoryId ?? n.method}-${n.effectiveFrom}`} style={styles.item}>
            <Txt style={styles.title}>
              {t(`sellerNotices.fee.${n.kind === "SALES" ? "sales" : "payment"}.${change}`, { target, before, after, date })}
            </Txt>
            <Txt variant="caption" dim>{t("sellerNotices.fee.published", { date: isoDate(n.publishedAt) })}</Txt>
            {change === "INCREASE" ? <Txt variant="caption" dim>{t("sellerNotices.fee.keepsOldRate", { date, before })}</Txt> : null}
          </View>
        );
      })}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  item: { gap: space.xs, paddingVertical: space.sm },
  title: { fontWeight: "600" },
});
