import { Chip, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { colorsOf, isSizeSoldOut, sizesOf } from "../catalog/variants";
import type { Product } from "../api/types";
import { useT } from "../i18n";

/** Size row then colour row. Sold-out sizes are shown but not selectable (FR-CUS-008). */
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
        {colors.map((c) => (
          <Chip key={c} label={c} selected={c === color} onPress={() => onColor(c)} />
        ))}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
