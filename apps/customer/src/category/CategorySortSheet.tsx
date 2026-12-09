import { GlassSheet, Icon, Press, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import type { SearchSort } from "../search/searchFilters";
import { CATEGORY_SORTS } from "./categoryQuery";

interface Props {
  visible: boolean;
  value: SearchSort;
  onPick: (sort: SearchSort) => void;
  onClose: () => void;
}

/** Sort bottom sheet. Picking a row applies the sort and closes; the checkmark marks the current choice only. */
export function CategorySortSheet({ visible, value, onPick, onClose }: Props) {
  const { t } = useT();
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.sheet}>
        <Txt variant="title">{t("category.sort.title")}</Txt>
        {CATEGORY_SORTS.map((s) => {
          const on = s.value === value;
          return (
            <Press
              key={s.value}
              onPress={() => {
                onPick(s.value);
                onClose();
              }}
              accessibilityRole="menuitem"
              accessibilityLabel={t(s.labelKey)}
              accessibilityState={{ selected: on }}
              style={styles.row}
            >
              <Txt variant="bodyLg">{t(s.labelKey)}</Txt>
              {on ? <Icon name="check" size={18} color={color.brand.bg} /> : null}
            </Press>
          );
        })}
      </View>
    </GlassSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { gap: space.xs, padding: space.lg },
  row: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", minHeight: 48 },
});
