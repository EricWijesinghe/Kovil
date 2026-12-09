import { Button, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { buildVariants, stockKey, type VariantAxes } from "./productDraft";

const digitsOnly = (s: string) => Number(s.replace(/\D/g, "")) || 0;

/** Axis editor: add or remove sizes and colours, then fill the stock cell for every combination. */
/** Non-generic setter so both the legacy wizard and the registration wizard can pass theirs. */
export type AxisSetter = (k: keyof VariantAxes, v: VariantAxes[keyof VariantAxes]) => void;

export function VariantsStep({ draft, set }: { draft: VariantAxes; set: AxisSetter }) {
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

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  tag: { flexDirection: "row", alignItems: "center", gap: space.xs },
  line: { flexDirection: "row", alignItems: "center", gap: space.sm },
});
