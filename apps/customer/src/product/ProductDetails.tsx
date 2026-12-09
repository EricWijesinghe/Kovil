import { Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { Product } from "../api/types";
import { TranslationChip } from "../components/TranslationChip";
import { useT } from "../i18n";

/**
 * Details section. The translated description is the default; the Translated chip switches the text
 * to the Korean original. Numbers and dimensions in the original text stay as the seller wrote them.
 */
export function ProductDetails({ product, showOriginal, onToggleOriginal }: {
  product: Product; showOriginal: boolean; onToggleOriginal: () => void;
}) {
  const { t } = useT();
  const text = (showOriginal ? product.originalDescription : product.description) ?? "";
  if (!text) return null;
  return (
    <View style={styles.section}>
      <View style={styles.header}>
        <Txt variant="caption" faint>{t("pdp.details")}</Txt>
        {product.originalAvailable ? <TranslationChip showOriginal={showOriginal} onToggle={onToggleOriginal} /> : null}
      </View>
      <Txt variant="body">{text}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  section: { gap: space.md, paddingHorizontal: space.xl },
  header: { flexDirection: "row", justifyContent: "space-between", alignItems: "center" },
});
