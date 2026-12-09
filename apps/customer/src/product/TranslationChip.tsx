import { Icon, Press, Txt, color, radius, space } from "@kovil/ui";
import { StyleSheet } from "react-native";
import { useT } from "../i18n";

/** Translated / original switch shown above the product title. Hidden when the product has no original to show. */
export function TranslationChip({ showOriginal, onToggle }: { showOriginal: boolean; onToggle: () => void }) {
  const { t } = useT();
  const label = showOriginal ? t("pdp.chip.original") : t("pdp.chip.translated");
  return (
    <Press onPress={onToggle} accessibilityRole="button" accessibilityLabel={label} style={styles.chip}>
      <Icon name="globe" size={14} color={color.text} />
      <Txt variant="caption">{label}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  chip: {
    flexDirection: "row", alignItems: "center", alignSelf: "flex-start", gap: space.xs + 2,
    paddingVertical: space.xs, paddingHorizontal: space.sm, borderRadius: radius.pill,
    borderWidth: 1, borderColor: color.solidGlassBorder, backgroundColor: color.solidGlass,
  },
});
