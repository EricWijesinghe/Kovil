import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { colorDotOf, colorLabelOf } from "../catalog/colorName";
import { colorsOf, findVariant, isSizeSoldOut, sizeLabelOf, sizesOf } from "../catalog/variants";
import type { Product } from "../api/types";
import { useT } from "../i18n";
import { stockState } from "../product/stock";

/** Size row then colour row. Sizes show the US size with the Korean size small; colours carry a dot and the buyer's-language name. Sold-out options are struck through and not selectable; low stock is labelled (FR-CUS-008). */
export function VariantPicker({ product, size, color, onSize, onColor }: {
  product: Product; size: string; color: string; onSize: (s: string) => void; onColor: (c: string) => void;
}) {
  const { t } = useT();
  const sizes = sizesOf(product);
  const colors = colorsOf(product, size);
  return (
    <View style={styles.wrap}>
      <Txt variant="caption" dim>{t("shop.size")}</Txt>
      <View style={styles.row}>
        {sizes.map((s) => {
          const out = isSizeSoldOut(product, s);
          const { label, kr } = sizeLabelOf(product, s);
          return (
            <Chip key={s} label={label} sub={kr ? t("shop.sizeKr", { size: kr }) : undefined} strike={out}
              selected={s === size} onPress={out ? undefined : () => onSize(s)} />
          );
        })}
      </View>
      <Txt variant="caption" dim>{t("shop.color")}</Txt>
      <View style={styles.row}>
        {colors.map((c) => {
          const variant = findVariant(product, size, c);
          const state = stockState(variant?.stock ?? 0);
          const name = variant ? colorLabelOf(variant, t) : c;
          return (
            <Chip key={c} label={name} dot={colorDotOf(variant?.colorCode)} strike={state === "out"} selected={c === color} onPress={state === "out" ? undefined : () => onColor(c)} />
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
