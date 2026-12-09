import { Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import type { SizeRow } from "../wizard/sellerApi";
import { COLOR_STANDARD, KR_SIZES, matchColorCode, missingMeasurements, TOP_SIZE_REFERENCE, toggleSize, toInches } from "./sizeMeasure";
import type { RegStepProps } from "./stepProps";

const cmValue = (n: number | undefined): string => (n === undefined ? "" : String(n));
const parseCm = (raw: string): number | undefined => (raw.trim() === "" ? undefined : Number(raw.replace(/[^\d.]/g, "")));
const cmWithInch = (cm: number | undefined): string => (cm === undefined ? "–" : `${cm}cm / ${toInches(cm)}in`);

/** s-reg-3: Korean sizes, required chest and length in cm, US/EU/UK/JP conversion preview, standard colour. */
export function SizeMeasureRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  const rows = draft.sizeChart;
  const missing = new Set(missingMeasurements(rows).map((m) => `${m.row}.${m.field}`));

  const setRow = (index: number, patch: { [K in keyof SizeRow]?: SizeRow[K] | undefined }) =>
    set("sizeChart", rows.map((r, i) => (i === index ? ({ ...r, ...patch } as SizeRow) : r)));
  const setColour = (name: string) => {
    set("colorName", name);
    set("colorCode", matchColorCode(name) ?? "");
  };

  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.reg.size.pick")}</Txt>
      <View style={styles.chips}>
        {KR_SIZES.map((size) => (
          <Chip key={size} label={size} selected={rows.some((r) => r.size === size)}
            onPress={() => set("sizeChart", toggleSize(rows, size))} />
        ))}
      </View>
      {rows.map((r, i) => (
        <View key={`${r.size}-${i}`} style={styles.row}>
          <Txt variant="caption" dim>{r.size}</Txt>
          <Field label={t("seller.reg.size.chest")} keyboardType="decimal-pad" value={cmValue(r.chestCm)}
            error={missing.has(`${i}.chestCm`) ? t("seller.reg.error.measurementRequired") : undefined}
            onChangeText={(v) => setRow(i, { chestCm: parseCm(v) })} />
          <Field label={t("seller.reg.size.length")} keyboardType="decimal-pad" value={cmValue(r.lengthCm)}
            error={missing.has(`${i}.lengthCm`) ? t("seller.reg.error.measurementRequired") : undefined}
            onChangeText={(v) => setRow(i, { lengthCm: parseCm(v) })} />
        </View>
      ))}
      {rows.length > 0 ? (
        <View style={{ gap: space.xs }}>
          <Txt variant="caption" dim>{t("seller.reg.size.previewTitle")}</Txt>
          {rows.map((r, i) => {
            const ref = TOP_SIZE_REFERENCE[r.size];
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
            onPress={() => { set("colorCode", c.code); set("colorName", c.en); }} />
        ))}
      </View>
      <Field label={t("seller.reg.color.freeName")} value={draft.colorName} onChangeText={setColour} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { gap: space.xs },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
