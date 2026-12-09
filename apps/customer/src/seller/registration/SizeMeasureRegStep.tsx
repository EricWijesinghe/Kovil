import { Chip, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { getSizeConversions, type SizeConversionRow, type SizeRow } from "../wizard/sellerApi";
import { COLOR_STANDARD, conversionFor, matchColorCode, mergeSizeRows, missingMeasurements, toInches } from "./sizeMeasure";
import type { RegStepProps } from "./stepProps";

const cmValue = (n: number | undefined): string => (n === undefined ? "" : String(n));
const parseCm = (raw: string): number | undefined => (raw.trim() === "" ? undefined : Number(raw.replace(/[^\d.]/g, "")));
const parseStock = (raw: string): number => Math.max(0, Math.floor(Number(raw.replace(/[^\d]/g, "")) || 0));
const cmWithInch = (cm: number | undefined): string => (cm === undefined ? "–" : `${cm}cm / ${toInches(cm)}in`);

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

/** s-reg-2 and s-reg-3: Korean sizes, cm measurements, US/EU/UK/JP preview, standard colour link, stock. */
export function SizeMeasureRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  const { table, failed } = useSizeConversions();
  const rows = draft.sizeChart;
  const missing = new Set(missingMeasurements(rows).map((m) => `${m.row}.${m.field}`));
  const sizesText = rows.map((r) => r.size).join(", ");
  const colourUnlinked = draft.colorName.trim() !== "" && draft.colorCode === "";

  const setRow = (index: number, patch: { [K in keyof SizeRow]?: SizeRow[K] | undefined }) =>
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
          <Field label={t("seller.reg.size.chest")} keyboardType="decimal-pad" value={cmValue(r.chestCm)}
            error={missing.has(`${i}.chestCm`) ? t("seller.reg.error.measurementRequired") : undefined}
            onChangeText={(v) => setRow(i, { chestCm: parseCm(v) })} />
          <Field label={t("seller.reg.size.length")} keyboardType="decimal-pad" value={cmValue(r.lengthCm)}
            error={missing.has(`${i}.lengthCm`) ? t("seller.reg.error.measurementRequired") : undefined}
            onChangeText={(v) => setRow(i, { lengthCm: parseCm(v) })} />
          <Field label={t("seller.reg.size.stock")} keyboardType="number-pad" value={String(draft.stock[r.size] ?? "")}
            onChangeText={(v) => set("stock", { ...draft.stock, [r.size]: parseStock(v) })} />
        </View>
      ))}
      {rows.length > 0 ? (
        <View style={{ gap: space.xs }}>
          <Txt variant="caption" dim>{t("seller.reg.size.previewTitle")}</Txt>
          {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.reg.size.conversionFailed")}</Txt> : null}
          {rows.map((r, i) => {
            const ref = conversionFor(r.size, table);
            return (
              <Txt key={`p-${r.size}-${i}`} variant="caption">
                {ref
                  ? `KR ${r.size} · US ${ref.us} · EU ${ref.eu} · UK ${ref.uk} · JP ${ref.jp} · ${t("seller.reg.size.chest")} ${cmWithInch(r.chestCm)} · ${t("seller.reg.size.length")} ${cmWithInch(r.lengthCm)}`
                  : `KR ${r.size} · ${t("seller.reg.size.noReference")}`}
              </Txt>
            );
          })}
          <Txt variant="caption" dim>{t("seller.reg.size.referenceOnly")}</Txt>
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
  row: { gap: space.xs },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
