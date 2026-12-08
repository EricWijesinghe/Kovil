import { Button, Chip, GlassSheet, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { FacetCount } from "../api/search";
import { useT } from "../i18n";
import { EMPTY_FILTERS, type SearchFilters } from "../search/searchFilters";

interface Props {
  visible: boolean;
  filters: SearchFilters;
  sizes: FacetCount[];
  colors: FacetCount[];
  onChange: (next: SearchFilters) => void;
  onClose: () => void;
}

/** Filter sheet for a category list. Size and colour options come from the server facets; changes apply at once. */
export function CategoryFilterSheet({ visible, filters, sizes, colors, onChange, onClose }: Props) {
  const { t } = useT();
  const pick = (key: "size" | "color", value: string) =>
    onChange({ ...filters, [key]: filters[key] === value ? undefined : value });
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.sheet}>
        <Txt variant="title">{t("category.filter.title")}</Txt>
        <Txt variant="caption" dim>{t("category.filter.size")}</Txt>
        <View style={styles.wrap}>
          {sizes.map((s) => (
            <Chip key={s.value} label={s.value} selected={filters.size === s.value} onPress={() => pick("size", s.value)} />
          ))}
        </View>
        <Txt variant="caption" dim>{t("category.filter.color")}</Txt>
        <View style={styles.wrap}>
          {colors.map((c) => (
            <Chip key={c.value} label={c.value} selected={filters.color === c.value} onPress={() => pick("color", c.value)} />
          ))}
        </View>
        <Chip
          label={t("shop.searchFilter.freeShipping")}
          selected={filters.freeShipping}
          onPress={() => onChange({ ...filters, freeShipping: !filters.freeShipping })}
        />
        <View style={styles.actions}>
          <Button label={t("category.filter.reset")} kind="glass" onPress={() => onChange({ ...EMPTY_FILTERS, q: filters.q, sort: filters.sort })} />
          <Button label={t("category.filter.done")} onPress={onClose} />
        </View>
      </View>
    </GlassSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { gap: space.md, padding: space.lg },
  wrap: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  actions: { flexDirection: "row", gap: space.sm },
});
