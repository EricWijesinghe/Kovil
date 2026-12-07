import { GlassIcon, Txt, space, type IconName } from "@kovil/ui";
import { ScrollView, StyleSheet, View } from "react-native";
import { CATEGORIES, type CategoryId } from "../catalog/categories";
import { useT } from "../i18n";

const CATEGORY_ICON: Record<CategoryId, IconName> = {
  tops: "tops",
  bottoms: "bottoms",
  outer: "outer",
  knit: "tops",
};

/** Clothing category tiles in launch order (ADR-030). Each tile is a glass icon with its label below. */
export function CategoryChips({ onSelect }: { onSelect: (id: CategoryId) => void }) {
  const { t } = useT();
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={styles.strip}>
      {CATEGORIES.map((c) => {
        const label = t(c.labelKey);
        return (
          <View key={c.id} style={styles.tile}>
            <GlassIcon name={CATEGORY_ICON[c.id]} tier="tile" size={56} label={label} onPress={() => onSelect(c.id)} />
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
});
