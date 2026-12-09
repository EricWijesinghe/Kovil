import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { colorsOf, findVariant, isSizeSoldOut, sizesOf } from "../catalog/variants";
import type { Product } from "../api/types";
import { useT } from "../i18n";
import { stockState } from "../product/stock";

/** Size row then colour row. Sold-out sizes and colours are struck through with "Sold out" and not selectable (C-29); low stock is labelled (FR-CUS-008). */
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
            <Chip key={s} label={out ? `${s} · ${t("shop.soldOut")}` : s} strike={out} selected={s === size} onPress={out ? undefined : () => onSize(s)} />
          );
        })}
      </View>
      <Txt variant="caption" dim>{t("shop.color")}</Txt>
      <View style={styles.row}>
        {colors.map((c) => {
          const stock = findVariant(product, size, c)?.stock ?? 0;
          const state = stockState(stock);
          const label = state === "out" ? `${c} · ${t("shop.soldOut")}` : c;
          return (
            <Chip key={c} label={label} strike={state === "out"} selected={c === color} onPress={state === "out" ? undefined : () => onColor(c)} />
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
