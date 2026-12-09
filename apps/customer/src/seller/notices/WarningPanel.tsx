import { Empty, GlassCard, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { SellerWarnings } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { isoDate } from "../money/logic";
import { warningPercent } from "./noticeLogic";

/** Sold-out warning meter and history (S-31 display, shown on the notices screen). Text carries the state, not colour alone. */
export function WarningPanel({ warnings }: { warnings: SellerWarnings }) {
  const { t } = useT();
  const fill = warningPercent(warnings.count, warnings.threshold);
  return (
    <GlassCard>
      <Txt variant="bodyLg" style={styles.heading}>{t("sellerNotices.warnings.title")}</Txt>
      <Txt>{t("sellerNotices.warnings.meter", { count: String(warnings.count), threshold: String(warnings.threshold) })}</Txt>
      <View style={styles.track} accessibilityRole="progressbar" accessibilityValue={{ min: 0, max: warnings.threshold, now: warnings.count }}>
        <View style={[styles.fill, { width: `${fill}%` }]} />
      </View>
      <Txt variant="caption" dim>{t("sellerNotices.warnings.rule", { threshold: String(warnings.threshold), days: String(warnings.blockDays) })}</Txt>
      {warnings.exposureBlockedUntil ? (
        <Txt tone={color.danger}>{t("sellerNotices.warnings.blocked", { date: isoDate(warnings.exposureBlockedUntil) })}</Txt>
      ) : null}
      <Txt variant="bodyLg" style={styles.heading}>{t("sellerNotices.warnings.history")}</Txt>
      {warnings.history.length === 0 ? <Empty text={t("sellerNotices.warnings.empty")} /> : null}
      {warnings.history.map((h) => (
        <View key={`${h.kind}-${h.createdAt}`} style={styles.row}>
          <Txt variant="caption" dim>{isoDate(h.createdAt)}</Txt>
          <Txt>{t(`sellerNotices.warnings.kind.${h.kind}`)}</Txt>
        </View>
      ))}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  heading: { fontWeight: "700", marginTop: space.sm },
  track: { height: 8, borderRadius: 4, backgroundColor: color.solidGlass, overflow: "hidden", marginVertical: space.xs },
  fill: { height: 8, backgroundColor: color.action.bg },
  row: { flexDirection: "row", justifyContent: "space-between", paddingVertical: space.xs, gap: space.md },
});
