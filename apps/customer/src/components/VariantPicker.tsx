import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { colorDotOf, colorLabelOf } from "../catalog/colorName";
import { colorsOf, findVariant, isSizeSoldOut, sizesOf } from "../catalog/variants";
import type { Product } from "../api/types";
import { useT } from "../i18n";
import { stockState } from "../product/stock";

/** Size row then colour row. Colour chips carry a dot and the buyer's-language name for standard colours. Sold-out sizes and colours are shown but not selectable; low stock is labelled (FR-CUS-008). */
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
          return (
            <Chip key={s} label={out ? `${s} · ${t("shop.soldOut")}` : s} selected={s === size} onPress={out ? undefined : () => onSize(s)} />
          );
        })}
      </View>
      <Txt variant="caption" dim>{t("shop.color")}</Txt>
      <View style={styles.row}>
        {colors.map((c) => {
          const variant = findVariant(product, size, c);
          const state = stockState(variant?.stock ?? 0);
          const name = variant ? colorLabelOf(variant, t) : c;
          const label = state === "out" ? `${name} · ${t("shop.soldOut")}` : name;
          return (
            <Chip key={c} label={label} dot={colorDotOf(variant?.colorCode)} selected={c === color} onPress={state === "out" ? undefined : () => onColor(c)} />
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
