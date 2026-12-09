import { Icon, Press, Txt, color, radius, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { Product } from "../api/types";
import { useT } from "../i18n";

/** Translated ↔ original toggle chip, shown in the product info row (P1-4). Renders nothing without an original. */
export function TranslationChip({ product, onToggle }: {
  product: Product; onToggle: () => void;
}) {
  const { t } = useT();
  if (!product.originalAvailable) return null;
  return (
    <Press onPress={onToggle} accessibilityRole="button" accessibilityLabel={t("shop.translationChip")} style={styles.chip}>
      <Icon name="globe" size={14} color={color.text} />
      <Txt variant="caption">{t("shop.translationChip")}</Txt>
    </Press>
  );
}

/**
 * Description section. Translated text by default; the TranslationChip switches to the Korean original.
 * Numbers and dimensions in the original text stay as the seller wrote them.
 */
export function ProductDetails({ product, showOriginal }: { product: Product; showOriginal: boolean }) {
  const { t } = useT();
  const text = (showOriginal ? product.originalDescription : product.description) ?? "";
  if (!text) return null;
  return (
    <View style={styles.section}>
      <Txt variant="caption" faint>{t("shop.details")}</Txt>
      <Txt variant="body">{text}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  section: { gap: space.md, paddingHorizontal: space.xl },
  chip: {
    flexDirection: "row", alignItems: "center", alignSelf: "flex-start", gap: space.xs + 2,
    paddingVertical: space.xs, paddingHorizontal: space.sm, borderRadius: radius.pill,
    borderWidth: 1, borderColor: color.solidGlassBorder, backgroundColor: color.solidGlass,
  },
});
