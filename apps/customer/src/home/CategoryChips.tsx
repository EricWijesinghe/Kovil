import { Chip, space } from "@kovil/ui";
import { ScrollView, StyleSheet } from "react-native";
import { CATEGORIES, type CategoryId } from "../catalog/categories";
import { useT } from "../i18n";

/** Clothing category chips in launch order (ADR-030). */
export function CategoryChips({ onSelect }: { onSelect: (id: CategoryId) => void }) {
  const { t } = useT();
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.strip}>
      {CATEGORIES.map((c) => <Chip key={c.id} label={t(c.labelKey)} onPress={() => onSelect(c.id)} />)}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  strip: { gap: space.sm, paddingVertical: space.xs },
});
