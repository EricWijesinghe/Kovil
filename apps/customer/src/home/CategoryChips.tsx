import { Press, Txt, space } from "@kovil/ui";
import { ScrollView, StyleSheet, View } from "react-native";
import { CATEGORIES, type CategoryId } from "../catalog/categories";
import { useT } from "../i18n";
import { MOCK_PRODUCTS } from "../mock/catalog";
import { CategoryPhoto } from "./CategoryPhoto";

/** Clothing category tiles in launch order (ADR-030). Each tile is a photo circle with its label below. */
export function CategoryChips({ onSelect }: { onSelect: (id: CategoryId) => void }) {
  const { t } = useT();
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.strip}>
      {CATEGORIES.map((c) => {
        const label = t(c.labelKey);
        const uri = MOCK_PRODUCTS.find((p) => p.category === c.id)?.images[0];
        return (
          <View key={c.id} style={styles.tile}>
            <Press onPress={() => onSelect(c.id)} accessibilityLabel={label} style={styles.press}>
              <CategoryPhoto uri={uri} />
            </Press>
            <Txt variant="caption">{label}</Txt>
          </View>
        );
      })}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  strip: { gap: space.md, paddingVertical: space.xs },
  tile: { alignItems: "center", gap: space.xs, width: 72 },
  press: { width: 56, height: 56 },
});
