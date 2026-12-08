import { Glass, Txt, color, formatCmInch, radius, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { SizeRow } from "../api/types";
import { useT } from "../i18n";

const COLS = ["chestCm", "waistCm", "lengthCm"] as const;
const LABEL_KEY: Record<(typeof COLS)[number], string> = {
  chestCm: "shop.chest", waistCm: "shop.waist", lengthCm: "shop.length",
};

const cellText = (cm: number | undefined) => (cm === undefined ? "–" : formatCmInch(cm));

/** Size chart in cm with inch alongside (For reference). Real table semantics for screen readers; columns with no data are hidden. */
export function SizeChart({ rows }: { rows: readonly SizeRow[] }) {
  const { t } = useT();
  const cols = COLS.filter((c) => rows.some((r) => r[c] !== undefined));
  if (rows.length === 0) return null;
  return (
    <Glass radius={radius.md} style={styles.box}>
      <View accessibilityRole="table" style={styles.table}>
        <View style={styles.line} accessibilityRole="row">
          <Txt variant="caption" dim style={styles.head}>{t("shop.size")}</Txt>
          {cols.map((c) => <Txt key={c} variant="caption" dim style={styles.cell}>{t(LABEL_KEY[c])}</Txt>)}
        </View>
        {rows.map((r) => (
          <View key={r.size} style={styles.line} accessibilityRole="row">
            <Txt variant="caption" style={styles.head}>{r.size}</Txt>
            {cols.map((c) => (
              <Txt key={c} variant="caption" style={styles.cell}>{cellText(r[c])}</Txt>
            ))}
          </View>
        ))}
      </View>
      <Txt variant="caption" faint>{t("shop.sizeChartNote")} {t("shop.forReference")}</Txt>
    </Glass>
  );
}

const styles = StyleSheet.create({
  box: { padding: space.md, gap: space.sm },
  table: { gap: space.xs },
  line: { flexDirection: "row", borderBottomWidth: StyleSheet.hairlineWidth, borderColor: color.glassBorder, paddingVertical: space.xs },
  head: { width: 56, fontWeight: "700" },
  cell: { flex: 1, textAlign: "center" },
});
