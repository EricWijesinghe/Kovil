import { Txt, color, radius, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { ReviewSummary } from "../../api/reviewTypes";
import { useT } from "../../i18n";
import { fitShares } from "../../reviews/fit";

const SEGMENTS = [
  { key: "SMALL", tone: color.trust.bg },
  { key: "TRUE_TO_SIZE", tone: color.success },
  { key: "LARGE", tone: color.warning.bg },
] as const;

/** "Runs small / true / large" split: stacked bar plus text legend, so meaning never rests on colour alone. */
export function FitBar({ fit }: { fit: ReviewSummary["fit"] }) {
  const { t } = useT();
  const shares = fitShares(fit);
  const spoken = SEGMENTS.map((s) => `${t(`reviews.fit.${s.key}`)} ${shares[s.key]}%`).join(", ");
  return (
    <View accessible accessibilityLabel={`${t("reviews.fitTitle")}: ${spoken}`} style={styles.wrap}>
      <View style={styles.track}>
        {SEGMENTS.map((s) => (shares[s.key] > 0 ? <View key={s.key} style={{ flex: shares[s.key], backgroundColor: s.tone }} /> : null))}
      </View>
      <View style={styles.legend}>
        {SEGMENTS.map((s) => (
          <View key={s.key} style={styles.item}>
            <View style={[styles.dot, { backgroundColor: s.tone }]} />
            <Txt variant="caption" dim>{t(`reviews.fit.${s.key}`)} {shares[s.key]}%</Txt>
          </View>
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  track: { flexDirection: "row", height: 10, borderRadius: radius.pill, overflow: "hidden", backgroundColor: color.light.bg },
  legend: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  item: { flexDirection: "row", alignItems: "center", gap: space.xs },
  dot: { width: 8, height: 8, borderRadius: 4 },
});
