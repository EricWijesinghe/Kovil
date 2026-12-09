import { Chip, Press, Txt, space } from "@kovil/ui";
import { ScrollView } from "react-native";
import { useT } from "../i18n";
import { EMPTY_FILTERS, SORT_OPTIONS, activeFilterCount, type SearchFilters, type SearchSort } from "./searchFilters";

interface Props {
  filters: SearchFilters;
  onChange: (next: SearchFilters) => void;
  onOpenFilters: () => void;
}

/** Top chip row: filter button (with count), sort chips, free-shipping toggle, reset. Details live in the filter sheet. */
export function SearchFilterBar({ filters, onChange, onOpenFilters }: Props) {
  const { t } = useT();
  const set = (patch: Partial<SearchFilters>) => onChange({ ...filters, ...patch });
  const count = activeFilterCount(filters);
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm, alignItems: "center" }}>
      <Chip
        label={count > 0 ? `${t("category.filter.title")} (${count})` : t("category.filter.title")}
        selected={count > 0}
        onPress={onOpenFilters}
      />
      {SORT_OPTIONS.map((s: SearchSort) => (
        <Chip key={s} label={t(`shop.searchFilter.sort.${s}`)} selected={filters.sort === s} onPress={() => set({ sort: s })} />
      ))}
      <Chip label={t("shop.searchFilter.freeShipping")} selected={filters.freeShipping} onPress={() => set({ freeShipping: !filters.freeShipping })} />
      <Press onPress={() => onChange({ ...EMPTY_FILTERS, q: filters.q })} accessibilityLabel={t("shop.searchFilter.reset")}>
        <Txt variant="caption">{t("shop.searchFilter.reset")}</Txt>
      </Press>
    </ScrollView>
  );
}
