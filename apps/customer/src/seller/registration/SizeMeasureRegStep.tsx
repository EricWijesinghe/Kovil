import { Chip, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { getSizeConversions, type SizeConversionRow, type SizeRow } from "../wizard/sellerApi";
import { COLOR_STANDARD, conversionFor, matchColorCode, MEASURE_FIELDS, mergeSizeRows, missingMeasurements, toInches, type MeasureField } from "./sizeMeasure";
import type { RegStepProps } from "./stepProps";

const cmValue = (n: number | undefined): string => (n === undefined ? "" : String(n));
const parseCm = (raw: string): number | undefined => (raw.trim() === "" ? undefined : Number(raw.replace(/[^\d.]/g, "")));
const cmWithInch = (cm: number | undefined): string => (cm === undefined ? "–" : `${cm}cm / ${toInches(cm)}in`);

/** i18n key for each measurement column (prototype s-reg-3 order). */
const FIELD_LABEL: Record<MeasureField, string> = {
  chestCm: "seller.reg.size.chest",
  lengthCm: "seller.reg.size.length",
  shoulderCm: "seller.reg.size.shoulder",
  sleeveCm: "seller.reg.size.sleeve",
};

/** Loads the server conversion table once. A failed load is reported, never hidden. */
function useSizeConversions(): { table: SizeConversionRow[]; failed: boolean } {
  const [state, setState] = useState<{ table: SizeConversionRow[]; failed: boolean }>({ table: [], failed: false });
  useEffect(() => {
    let live = true;
    getSizeConversions()
      .then((table) => live && setState({ table, failed: false }))
      .catch(() => live && setState({ table: [], failed: true }));
    return () => {
      live = false;
    };
  }, []);
  return state;
}

/** s-reg-2 and s-reg-3: Korean sizes, four required cm measurements, US/EU/UK/JP preview, standard colour link (stock lives on the options step). */
export function SizeMeasureRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  const { table, failed } = useSizeConversions();
  const rows = draft.sizeChart;
  const missing = new Set(missingMeasurements(rows).map((m) => `${m.row}.${m.field}`));
  const sizesText = rows.map((r) => r.size).join(", ");
  const colourUnlinked = draft.colorName.trim() !== "" && draft.colorCode === "";

  const setRow = (index: number, patch: Partial<Record<MeasureField, number | undefined>>) =>
    set("sizeChart", rows.map((r, i) => (i === index ? ({ ...r, ...patch } as SizeRow) : r)));
  const setColourName = (name: string) => {
    set("colorName", name);
    set("colorCode", matchColorCode(name) ?? "");
  };
  const linkColour = (code: string, en: string) => {
    set("colorCode", code);
    if (draft.colorName.trim() === "") set("colorName", en);
  };

  return (
    <GlassCard strong>
      <Field label={t("seller.reg.size.sizes")} value={sizesText}
        onChangeText={(v) => set("sizeChart", mergeSizeRows(v, rows))} />
      {rows.map((r, i) => (
        <View key={`${r.size}-${i}`} style={styles.row}>
          <Txt variant="caption" dim>{r.size}</Txt>
          {MEASURE_FIELDS.map((field) => (
            <Field key={field} label={t(FIELD_LABEL[field])} keyboardType="decimal-pad" value={cmValue(r[field])}
              error={missing.has(`${i}.${field}`) ? t("seller.reg.error.measurementRequired") : undefined}
              onChangeText={(v) => setRow(i, { [field]: parseCm(v) })} />
          ))}
        </View>
      ))}
      {rows.length > 0 ? (
        <View style={{ gap: space.xs }}>
          <Txt variant="caption" dim>{t("seller.reg.size.previewTitle")}</Txt>
          {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.reg.size.conversionFailed")}</Txt> : null}
          <View style={styles.row}>
            {["KR", "US", "EU", "UK", "JP"].map((h) => <Txt key={h} variant="caption" dim>{h}</Txt>)}
          </View>
          {rows.map((r, i) => {
            const ref = conversionFor(r.size, table);
            return (
              <View key={`p-${r.size}-${i}`} style={styles.row}>
                <Txt variant="caption">{r.size}</Txt>
                <Txt variant="caption">{ref ? ref.us : "–"}</Txt>
                <Txt variant="caption">{ref ? ref.eu : "–"}</Txt>
                <Txt variant="caption">{ref ? ref.uk : "–"}</Txt>
                <Txt variant="caption">{ref ? ref.jp : "–"}</Txt>
                {ref ? null : <Txt variant="caption" dim>{t("seller.reg.size.noReference")}</Txt>}
              </View>
            );
          })}
          <Txt variant="caption" dim>{t("seller.reg.size.referenceOnly")}</Txt>
          <Txt variant="caption" dim>
            {rows.map((r) => `${r.size}: ${cmWithInch(r.chestCm)} · ${cmWithInch(r.lengthCm)}`).join(" | ")}
          </Txt>
        </View>
      ) : null}
      <Txt variant="caption" dim>{t("seller.reg.color.label")}</Txt>
      <View style={styles.chips}>
        {COLOR_STANDARD.map((c) => (
          <Chip key={c.code} label={t(`seller.reg.color.${c.code}`)} selected={draft.colorCode === c.code}
            onPress={() => linkColour(c.code, c.en)} />
        ))}
      </View>
      <Field label={t("seller.reg.color.freeName")} value={draft.colorName} onChangeText={setColourName}
        error={colourUnlinked ? t("seller.reg.color.unlinked") : undefined} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { gap: space.xs, flexDirection: "row", flexWrap: "wrap", alignItems: "center" },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
