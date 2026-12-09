import { Press, Txt, space } from "@kovil/ui";
import { ScrollView, StyleSheet, View } from "react-native";
import { CATEGORIES, type CategoryId } from "../catalog/categories";
import { useT } from "../i18n";
import { MOCK_PRODUCTS } from "../mock/catalog";
import { categoriesWithPhoto } from "./categoryPhotos";
import { CategoryPhoto } from "./CategoryPhoto";

const photoOf = (id: string) => MOCK_PRODUCTS.find((p) => p.category === id)?.images[0];

/** Clothing category photo circles in launch order (ADR-030). Categories without a photo are hidden; no empty circles. */
export function CategoryChips({ onSelect }: { onSelect: (id: CategoryId) => void }) {
  const { t } = useT();
  const items = categoriesWithPhoto(CATEGORIES, photoOf);
  if (items.length === 0) return null;
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.strip}>
      {items.map((c) => {
        const label = t(c.labelKey);
        return (
          <View key={c.id} style={styles.tile}>
            <Press onPress={() => onSelect(c.id)} accessibilityLabel={label} style={styles.press}>
              <CategoryPhoto uri={c.uri} />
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
