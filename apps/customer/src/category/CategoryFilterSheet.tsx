import { Button, Chip, GlassSheet, Txt, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { FacetCount } from "../api/search";
import { useT } from "../i18n";
import { EMPTY_FILTERS, PRICE_BANDS, type SearchFilters } from "../search/searchFilters";

export interface CategoryChoice {
  id: string;
  name: string;
  count: number;
}

interface Props {
  visible: boolean;
  filters: SearchFilters;
  sizes: FacetCount[];
  colors: FacetCount[];
  /** Category facet rows (search screen only). Omitted on a category list, which is already scoped. */
  categories?: CategoryChoice[];
  /** Full match count for the current filters; shown on the apply button. */
  total: number | null;
  onChange: (next: SearchFilters) => void;
  onClose: () => void;
}

/** Shared filter sheet: category, size, price band, colour, free shipping. Changes apply at once; the button shows the result count. */
export function CategoryFilterSheet({ visible, filters, sizes, colors, categories, total, onChange, onClose }: Props) {
  const { t } = useT();
  const pick = (key: "size" | "color", value: string) =>
    onChange({ ...filters, [key]: filters[key] === value ? undefined : value });
  const pickCategory = (id: string) => onChange({ ...filters, categoryId: filters.categoryId === id ? undefined : id });
  const pickBand = (index: number) => onChange({ ...filters, priceBand: filters.priceBand === index ? undefined : index });
  const keepSearch = { q: filters.q, sort: filters.sort };
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.sheet}>
        <Txt variant="title">{t("category.filter.title")}</Txt>
        {categories && categories.length > 0 ? (
          <>
            <Txt variant="caption" dim>{t("category.filter.category")}</Txt>
            <View style={styles.wrap}>
              {categories.map((c) => (
                <Chip key={c.id} label={`${c.name} (${c.count})`} selected={filters.categoryId === c.id} onPress={() => pickCategory(c.id)} />
              ))}
            </View>
          </>
        ) : null}
        <Txt variant="caption" dim>{t("category.filter.size")}</Txt>
        <View style={styles.wrap}>
          {sizes.map((s) => (
            <Chip key={s.value} label={s.value} selected={filters.size === s.value} onPress={() => pick("size", s.value)} />
          ))}
        </View>
        <Txt variant="caption" dim>{t("category.filter.price")}</Txt>
        <View style={styles.wrap}>
          {PRICE_BANDS.map((band, i) => (
            <Chip key={i} label={priceLabel(band, t)} selected={filters.priceBand === i} onPress={() => pickBand(i)} />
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
          <Button label={t("category.filter.reset")} kind="glass" onPress={() => onChange({ ...EMPTY_FILTERS, ...keepSearch })} />
          <Button label={total === null ? t("category.filter.done") : t("category.filter.showResults", { count: total })} onPress={onClose} />
        </View>
      </View>
    </GlassSheet>
  );
}

function priceLabel(band: { min?: number; max?: number }, t: ReturnType<typeof useT>["t"]): string {
  if (band.min === undefined) return t("category.filter.priceUnder", { max: formatKrw(band.max ?? 0) });
  if (band.max === undefined) return t("category.filter.priceFrom", { min: formatKrw(band.min) });
  return t("category.filter.priceRange", { min: formatKrw(band.min), max: formatKrw(band.max) });
}

const styles = StyleSheet.create({
  sheet: { gap: space.md, padding: space.lg },
  wrap: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  actions: { flexDirection: "row", gap: space.sm },
});
