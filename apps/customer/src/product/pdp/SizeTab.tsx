import { Chip, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import type { SizeReference, SizeRow } from "../../api/types";
import { preferredSizeSystem } from "../../catalog/sizeConversion";
import { useT } from "../../i18n";
import { MeasurementNote } from "../MeasurementNote";
import { SIZE_SYSTEMS, sizeTable, toInch, type SizeSystem } from "./pdpModel";

const MEASURE_KEY = { chestCm: "shop.chest", waistCm: "shop.waist", lengthCm: "shop.length", shoulderCm: "pdpx.size.shoulder", sleeveCm: "pdpx.size.sleeve" } as const;

/** Size tab (c-product-size): system chips, buyer's size ↔ KR with cm/inch, the for-reference note and How to measure. */
export function SizeTab({ rows, refs, highlight }: { rows: readonly SizeRow[]; refs: readonly SizeReference[] | undefined; highlight: string }) {
  const { t } = useT();
  const [system, setSystem] = useState<SizeSystem>(preferredSizeSystem() ?? "US");
  const table = sizeTable(rows, refs, system);
  return (
    <View style={styles.wrap}>
      <View style={styles.head}>
        <Txt variant="bodyLg">{t("pdpx.size.chart")}</Txt>
        <View style={styles.chips}>
          {SIZE_SYSTEMS.map((s) => <Chip key={s} label={s} selected={s === system} onPress={() => setSystem(s)} />)}
        </View>
      </View>
      {rows.length === 0 ? (
        <Txt variant="body" dim>{t("pdpx.size.empty")}</Txt>
      ) : (
        <View accessibilityRole="table" style={styles.table}>
          <View style={[styles.line, styles.headLine]} accessibilityRole="row">
            <Txt variant="caption" dim style={styles.cell}>{system}</Txt>
            <Txt variant="caption" dim style={styles.cell}>KR</Txt>
            {table.measures.map((m) => <Txt key={m} variant="caption" dim style={styles.cell}>{t(MEASURE_KEY[m])}</Txt>)}
          </View>
          {table.rows.map((r) => (
            <View key={r.kr} style={[styles.line, r.kr === highlight && styles.on]} accessibilityRole="row">
              <Txt variant="body" style={styles.cell}>{r.converted}</Txt>
              <Txt variant="body" style={styles.cell}>{r.kr}</Txt>
              {r.cells.map((cm, i) => (
                <View key={i} style={styles.cell}>
                  <Txt variant="body">{cm === undefined ? "–" : `${cm}cm`}</Txt>
                  {cm === undefined ? null : <Txt variant="caption" faint>{`${toInch(cm)}in`}</Txt>}
                </View>
              ))}
            </View>
          ))}
        </View>
      )}
      <MeasurementNote sizeChart={rows} />
      <Txt variant="caption" dim>{t("pdpx.size.note")}</Txt>
      <Txt variant="bodyLg">{t("pdpx.size.howTo")}</Txt>
      <Txt variant="body"><Txt variant="body" style={styles.bold}>{t("shop.chest")}</Txt> {t("pdpx.size.chestHow")}</Txt>
      <Txt variant="body"><Txt variant="body" style={styles.bold}>{t("shop.waist")}</Txt> {t("pdpx.size.waistHow")}</Txt>
      <Txt variant="body"><Txt variant="body" style={styles.bold}>{t("shop.length")}</Txt> {t("pdpx.size.lengthHow")}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { padding: space.lg, gap: space.md },
  head: { gap: space.sm },
  chips: { flexDirection: "row", gap: space.sm },
  table: { borderTopWidth: 1, borderColor: color.line },
  line: { flexDirection: "row", paddingVertical: space.sm, borderBottomWidth: 1, borderColor: color.line },
  headLine: { backgroundColor: color.light.paper },
  on: { backgroundColor: color.brand.wash },
  cell: { flex: 1, alignItems: "center" },
  bold: { fontWeight: "700" },
});
