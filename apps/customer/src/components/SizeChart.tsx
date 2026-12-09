import { Chip, Glass, Txt, color, formatCmInch, radius, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import type { SizeReference, SizeRow } from "../api/types";
import { useT } from "../i18n";
import { SIZE_SYSTEMS, type SizeSystem, countrySizeLabel, hasReference } from "./sizeReference";

const COLS = ["chestCm", "waistCm", "lengthCm"] as const;
const LABEL_KEY: Record<(typeof COLS)[number], string> = {
  chestCm: "shop.chest", waistCm: "shop.waist", lengthCm: "shop.length",
};
const SYSTEM_LABEL: Record<SizeSystem, string> = { us: "US", eu: "EU", uk: "UK", jp: "JP" };

const cellText = (cm: number | undefined) => (cm === undefined ? "–" : formatCmInch(cm));

/**
 * Size chart: country size chosen by the buyer (converted, for reference only), the Korean size beside it,
 * and measurements in cm with inches alongside. Columns with no data are hidden.
 */
export function SizeChart({ rows, references = [] }: { rows: readonly SizeRow[]; references?: readonly SizeReference[] }) {
  const { t } = useT();
  const [system, setSystem] = useState<SizeSystem>("us");
  const cols = COLS.filter((c) => rows.some((r) => r[c] !== undefined));
  if (rows.length === 0) return null;
  return (
    <Glass radius={radius.md} style={styles.box}>
      <View style={styles.systems}>
        <Txt variant="caption" dim>{t("shop.sizeSystem")}</Txt>
        {SIZE_SYSTEMS.map((s) => (
          <Chip key={s} label={SYSTEM_LABEL[s]} selected={s === system} onPress={() => setSystem(s)} />
        ))}
      </View>
      <View accessibilityRole="table" style={styles.table}>
        <View style={styles.line} accessibilityRole="row">
          <Txt variant="caption" dim style={styles.head}>{t("shop.size")}</Txt>
          {cols.map((c) => <Txt key={c} variant="caption" dim style={styles.cell}>{t(LABEL_KEY[c])}</Txt>)}
        </View>
        {rows.map((r) => (
          <View key={r.size} style={styles.line} accessibilityRole="row">
            <View style={styles.head}>
              <Txt variant="caption" style={styles.bold}>{countrySizeLabel(r, references, system)}</Txt>
              {hasReference(r, references) ? <Txt variant="caption" faint>{t("shop.krSize", { size: r.size })}</Txt> : null}
            </View>
            {cols.map((c) => (
              <Txt key={c} variant="caption" style={styles.cell}>{cellText(r[c])}</Txt>
            ))}
          </View>
        ))}
      </View>
      <Txt variant="caption" faint>{t("shop.sizeChartNote")} {t("shop.forReference")}</Txt>
      {references.length > 0 ? <Txt variant="caption" faint>{t("shop.sizeConvertedNote")}</Txt> : null}
    </Glass>
  );
}

const styles = StyleSheet.create({
  box: { padding: space.md, gap: space.sm },
  systems: { flexDirection: "row", flexWrap: "wrap", alignItems: "center", gap: space.xs + 2 },
  table: { gap: space.xs },
  line: { flexDirection: "row", borderBottomWidth: StyleSheet.hairlineWidth, borderColor: color.glassBorder, paddingVertical: space.xs },
  head: { width: 72 },
  bold: { fontWeight: "700" },
  cell: { flex: 1, textAlign: "center" },
});
