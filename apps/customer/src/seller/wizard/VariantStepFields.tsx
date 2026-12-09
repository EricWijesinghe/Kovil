import { Button, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { buildVariants, colorKey, linkColor, matchStandardColor, stockKey, type ProductWizardDraft } from "./productDraft";
import type { DraftSetter } from "./ProductStepFields";
import { listColorStandards, type ColorOption, type SizeRow } from "./sellerApi";

interface StepProps { draft: ProductWizardDraft; set: DraftSetter }

const digitsOnly = (s: string) => Number(s.replace(/\D/g, "")) || 0;


/** Axis editor: sizes, colours (each linked to a standard colour), then stock per combination. */
export function VariantsStep({ draft, set, token }: StepProps & { token: string | undefined }) {
  const { t } = useT();
  const [sizeInput, setSizeInput] = useState("");
  const [colorInput, setColorInput] = useState("");
  const [standards, setStandards] = useState<ColorOption[]>([]);
  useEffect(() => {
    let live = true;
    // A failed load leaves the picker empty; colours then stay unlinked and the step explains why.
    listColorStandards(token).then((o) => { if (live) setStandards(o); }).catch(() => { if (live) setStandards([]); });
    return () => { live = false; };
  }, [token]);
  const addSize = () => {
    const v = sizeInput.trim();
    if (!v) return;
    set("sizes", [...draft.sizes, v]);
    setSizeInput("");
  };
  const addColor = () => {
    const v = colorInput.trim();
    if (!v) return;
    const linked = matchStandardColor(v, standards);
    set("colors", [...draft.colors, v]);
    if (linked) set("colorLinks", linkColor(draft, v, linked).colorLinks);
    setColorInput("");
  };
  const removeFrom = (key: "sizes" | "colors", i: number) => set(key, draft[key].filter((_, j) => j !== i));
  const setStock = (size: string, c: string, v: string) =>
    set("stock", { ...draft.stock, [stockKey(size, c)]: digitsOnly(v) });
  const cells = buildVariants(draft);
  const labelOf = (code: string) => standards.find((o) => o.code === code)?.nameEn ?? code;

  return (
    <GlassCard strong>
      <Field label={t("seller.wizard.sizeAxis")} value={sizeInput} onChangeText={setSizeInput} />
      <Button label={t("seller.wizard.addSize")} kind="glass" onPress={addSize} />
      <AxisList items={draft.sizes} onRemove={(i) => removeFrom("sizes", i)} label={t("seller.wizard.removeAxis")} />
      <Field label={t("seller.wizard.colorAxis")} value={colorInput} onChangeText={setColorInput} />
      <Button label={t("seller.wizard.addColor")} kind="glass" onPress={addColor} />
      <AxisList items={draft.colors} onRemove={(i) => removeFrom("colors", i)} label={t("seller.wizard.removeAxis")} />
      {draft.colors.map((c) => {
        const code = draft.colorLinks[colorKey(c)];
        return (
          <View key={c} style={styles.col}>
            <Txt variant="caption" dim>
              {c} · {code ? `${t("seller.wizard.colorLinkedTo")}: ${labelOf(code)}` : t("seller.wizard.colorLinkNeeded")}
            </Txt>
            {code ? null : (
              <View style={styles.row}>
                {standards.map((o) => (
                  <Press key={o.code} accessibilityLabel={o.nameEn} onPress={() => set("colorLinks", linkColor(draft, c, o.code).colorLinks)}>
                    <View style={styles.tag}><Txt variant="caption">{o.nameEn}</Txt></View>
                  </Press>
                ))}
              </View>
            )}
          </View>
        );
      })}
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

/** Measurements in cm, one row per size label. Blank size labels fail validation. */
export function SizeChartStep({ draft, set }: StepProps) {
  const { t } = useT();
  const rows = draft.sizeChart;
  const update = (i: number, patch: RowPatch) =>
    set("sizeChart", rows.map((r, j) => (j === i ? withoutUndefined({ ...r, ...patch }) : r)));
  return (
    <GlassCard strong>
      <Button label={t("seller.wizard.addRow")} kind="glass" onPress={() => set("sizeChart", [...rows, { size: "" }])} />
      {rows.map((r, i) => (
        <View key={i} style={styles.col}>
          <Field label={t("seller.wizard.sizeLabel")} value={r.size} onChangeText={(v) => update(i, { size: v })} />
          <View style={styles.row}>
            <Field label={t("seller.wizard.chestCm")} value={r.chestCm === undefined ? "" : String(r.chestCm)} keyboardType="decimal-pad"
              style={styles.half} onChangeText={(v) => update(i, { chestCm: cm(v) })} />
            <Field label={t("seller.wizard.waistCm")} value={r.waistCm === undefined ? "" : String(r.waistCm)} keyboardType="decimal-pad"
              style={styles.half} onChangeText={(v) => update(i, { waistCm: cm(v) })} />
            <Field label={t("seller.wizard.lengthCm")} value={r.lengthCm === undefined ? "" : String(r.lengthCm)} keyboardType="decimal-pad"
              style={styles.half} onChangeText={(v) => update(i, { lengthCm: cm(v) })} />
          </View>
          <Press accessibilityLabel={t("seller.wizard.removeRow")} onPress={() => set("sizeChart", rows.filter((_, j) => j !== i))}>
            <Icon name="close" size={16} color={color.danger} />
          </Press>
        </View>
      ))}
    </GlassCard>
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
