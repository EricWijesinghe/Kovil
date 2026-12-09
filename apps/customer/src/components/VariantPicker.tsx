import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { colorDotOf, colorLabelOf } from "../catalog/colorName";
import { colorsOf, findVariant, isSizeSoldOut, optionChip, sizesOf } from "../catalog/variants";
import type { Product } from "../api/types";
import { useT } from "../i18n";
import { stockState } from "../product/stock";
import { preferredSizeSystem, sizeLabel } from "../catalog/sizeConversion";

/** Size row then colour row. US-style size with the Korean size small; colours carry a dot and the buyer's-language name (C-26); sold-out sizes and colours are struck through with "Sold out" and not selectable (C-29, C-25). */
export function VariantPicker({ product, size, color, onSize, onColor }: {
  product: Product; size: string; color: string; onSize: (s: string) => void; onColor: (c: string) => void;
}) {
  const { t } = useT();
  const soldOut = t("shop.soldOut");
  const sizes = sizesOf(product);
  const colors = colorsOf(product, size);
  const system = preferredSizeSystem();
  return (
    <View style={styles.wrap}>
      <Txt variant="caption" dim>{t("shop.size")}</Txt>
      <View style={styles.row}>
        {sizes.map((s) => {
          const chip = optionChip(sizeLabel(product.sizeReference, s, system), isSizeSoldOut(product, s), soldOut);
          return (
            <Chip key={s} label={chip.label} strike={chip.strike} selected={s === size} onPress={chip.selectable ? () => onSize(s) : undefined} />
          );
        })}
      </View>
      <Txt variant="caption" dim>{t("shop.color")}</Txt>
      <View style={styles.row}>
        {colors.map((c) => {
          const variant = findVariant(product, size, c);
          const chip = optionChip(variant ? colorLabelOf(variant, t) : c, stockState(variant?.stock ?? 0) === "out", soldOut);
          return (
            <Chip key={c} label={chip.label} dot={colorDotOf(variant?.colorCode)} strike={chip.strike} selected={c === color} onPress={chip.selectable ? () => onColor(c) : undefined} />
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
