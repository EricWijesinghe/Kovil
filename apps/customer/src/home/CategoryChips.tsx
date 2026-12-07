import { color, Glass, Icon, Press, Txt, radius, space, type IconName } from "@kovil/ui";
import { ScrollView, StyleSheet, View } from "react-native";
import { CATEGORIES, type CategoryId } from "../catalog/categories";
import { useT } from "../i18n";

/** Full-strength ink glyph, 24 pt, centred in a 56 pt glass tile. */
const ICON_SIZE = 24;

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
            <Press onPress={() => onSelect(c.id)} accessibilityLabel={label} style={styles.press}>
              <Glass radius={radius.md} style={styles.tileGlass}>
                <View style={styles.center}>
                  <Icon name={CATEGORY_ICON[c.id]} size={ICON_SIZE} color={color.ink} />
                </View>
              </Glass>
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
  tileGlass: { width: 56, height: 56 },
  center: { flex: 1, alignItems: "center", justifyContent: "center" },
});
