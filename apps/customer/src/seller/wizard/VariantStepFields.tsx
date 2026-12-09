import { Button, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { TOP_SIZE_REFERENCE, toInches } from "../registration/sizeMeasure";
import { buildVariants, stockKey, type ProductWizardDraft } from "./productDraft";
import type { DraftSetter } from "./ProductStepFields";
import type { SizeRow } from "./sellerApi";

interface StepProps { draft: ProductWizardDraft; set: DraftSetter }

const digitsOnly = (s: string) => Number(s.replace(/\D/g, "")) || 0;


/** Axis editor: add or remove sizes and colours, then fill the stock cell for every combination. */
export function VariantsStep({ draft, set }: StepProps) {
  const { t } = useT();
  const [sizeInput, setSizeInput] = useState("");
  const [colorInput, setColorInput] = useState("");
  const addTo = (key: "sizes" | "colors", input: string, clear: () => void) => {
    const v = input.trim();
    if (!v) return;
    set(key, [...draft[key], v]);
    clear();
  };
  const removeFrom = (key: "sizes" | "colors", i: number) => set(key, draft[key].filter((_, j) => j !== i));
  const setStock = (size: string, c: string, v: string) =>
    set("stock", { ...draft.stock, [stockKey(size, c)]: digitsOnly(v) });
  const cells = buildVariants(draft);

  return (
    <GlassCard strong>
      <Field label={t("seller.wizard.sizeAxis")} value={sizeInput} onChangeText={setSizeInput} />
      <Button label={t("seller.wizard.addSize")} kind="glass" onPress={() => addTo("sizes", sizeInput, () => setSizeInput(""))} />
      <AxisList items={draft.sizes} onRemove={(i) => removeFrom("sizes", i)} label={t("seller.wizard.removeAxis")} />
      <Field label={t("seller.wizard.colorAxis")} value={colorInput} onChangeText={setColorInput} />
      <Button label={t("seller.wizard.addColor")} kind="glass" onPress={() => addTo("colors", colorInput, () => setColorInput(""))} />
      <AxisList items={draft.colors} onRemove={(i) => removeFrom("colors", i)} label={t("seller.wizard.removeAxis")} />
      {cells.map((v) => (
        <View key={`${v.size}|${v.color}`} style={styles.line}>
          <Txt style={{ flex: 1 }}>{v.size} · {v.color}</Txt>
          <Field label={t("seller.stock")} value={String(v.stock)} keyboardType="number-pad" style={{ width: 72 }}
            onChangeText={(s) => setStock(v.size, v.color, s)} />
        </View>
      ))}
    </GlassCard>
  );
}

function AxisList({ items, onRemove, label }: { items: string[]; onRemove: (i: number) => void; label: string }) {
  return (
    <View style={styles.row}>
      {items.map((s, i) => (
        <Press key={`${s}-${i}`} accessibilityLabel={label} onPress={() => onRemove(i)}>
          <View style={styles.tag}>
            <Txt variant="caption" dim>{s}</Txt>
            <Icon name="close" size={12} color={color.textDim} />
          </View>
        </Press>
      ))}
    </View>
  );
}

type RowPatch = { [K in keyof SizeRow]?: SizeRow[K] | undefined };

/** A cleared measurement (undefined) drops its key: exactOptionalPropertyTypes forbids undefined values. */
const withoutUndefined = ({ size = "", chestCm, waistCm, lengthCm }: RowPatch): SizeRow => ({
  size,
  ...(chestCm === undefined ? {} : { chestCm }),
  ...(waistCm === undefined ? {} : { waistCm }),
  ...(lengthCm === undefined ? {} : { lengthCm }),
});

/**
 * Korean sizes with cm measurements (S-07). Chest and length are required for every size and show
 * an error state until filled; a Korean top size previews its US/EU/UK/JP reference sizes.
 */
export function SizeChartStep({ draft, set }: StepProps) {
  const { t } = useT();
  const rows = draft.sizeChart;
  const update = (i: number, patch: RowPatch) =>
    set("sizeChart", rows.map((r, j) => (j === i ? withoutUndefined({ ...r, ...patch }) : r)));
  const requiredError = (v: number | undefined) => (v === undefined ? t("seller.product.error.measurementRequired") : undefined);
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.wizard.measurementsHint")}</Txt>
      <Button label={t("seller.wizard.addRow")} kind="glass" onPress={() => set("sizeChart", [...rows, { size: "" }])} />
      {rows.map((r, i) => (
        <View key={i} style={styles.col}>
          <Field label={t("seller.wizard.sizeLabel")} value={r.size} onChangeText={(v) => update(i, { size: v })} />
          <View style={styles.row}>
            <Field label={t("seller.wizard.chestCm")} value={r.chestCm === undefined ? "" : String(r.chestCm)} keyboardType="decimal-pad"
              style={styles.half} error={requiredError(r.chestCm)} onChangeText={(v) => update(i, { chestCm: cm(v) })} />
            <Field label={t("seller.wizard.waistCm")} value={r.waistCm === undefined ? "" : String(r.waistCm)} keyboardType="decimal-pad"
              style={styles.half} onChangeText={(v) => update(i, { waistCm: cm(v) })} />
            <Field label={t("seller.wizard.lengthCm")} value={r.lengthCm === undefined ? "" : String(r.lengthCm)} keyboardType="decimal-pad"
              style={styles.half} error={requiredError(r.lengthCm)} onChangeText={(v) => update(i, { lengthCm: cm(v) })} />
          </View>
          <ConversionLine size={r.size} chestCm={r.chestCm} lengthCm={r.lengthCm} />
          <Press accessibilityLabel={t("seller.wizard.removeRow")} onPress={() => set("sizeChart", rows.filter((_, j) => j !== i))}>
            <Icon name="close" size={16} color={color.danger} />
          </Press>
        </View>
      ))}
    </GlassCard>
  );
}

/** US/EU/UK/JP reference for a Korean top size, and cm with inches. Reference only. */
function ConversionLine({ size, chestCm, lengthCm }: { size: string; chestCm: number | undefined; lengthCm: number | undefined }) {
  const { t } = useT();
  const ref = TOP_SIZE_REFERENCE[size.trim()];
  const inches = chestCm !== undefined && lengthCm !== undefined
    ? `${chestCm}cm / ${toInches(chestCm)}in · ${lengthCm}cm / ${toInches(lengthCm)}in`
    : null;
  return (
    <View style={{ gap: space.xs }}>
      <Txt variant="caption" dim>
        {ref ? `KR ${size} · US ${ref.us} · EU ${ref.eu} · UK ${ref.uk} · JP ${ref.jp}` : t("seller.wizard.noConversion")}
        {" · "}{t("seller.wizard.referenceOnly")}
      </Txt>
      {inches ? <Txt variant="caption" dim>{inches}</Txt> : null}
    </View>
  );
}

/** Empty or non-numeric input clears the measurement; decimals are kept. */
function cm(v: string): number | undefined {
  const n = Number(v.replace(/[^0-9.]/g, ""));
  return v.trim() === "" || Number.isNaN(n) ? undefined : n;
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm, alignItems: "center" },
  col: { gap: space.xs },
  tag: { flexDirection: "row", alignItems: "center", gap: space.xs },
  line: { flexDirection: "row", alignItems: "center", gap: space.sm },
  half: { flex: 1, minWidth: 80 },
});
