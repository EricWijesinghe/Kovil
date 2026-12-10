import { Chip, Press, Txt, space } from "@kovil/ui";
import { ScrollView, View } from "react-native";
import type { SearchFacets } from "../api/search";
import { useT } from "../i18n";
import { EMPTY_FILTERS, SORT_OPTIONS, type SearchFilters, type SearchSort } from "./searchFilters";

interface Props {
  filters: SearchFilters;
  facets: SearchFacets | null;
  onChange: (next: SearchFilters) => void;
  onOpenFilters: () => void;
}

/** Filter sheet entry, sort chips, free-shipping toggle and facet chips (size, colour, fit) with counts from the server. */
export function SearchFilterBar({ filters, facets, onChange, onOpenFilters }: Props) {
  const { t } = useT();
  const set = (patch: Partial<SearchFilters>) => onChange({ ...filters, ...patch });
  const toggle = (key: "size" | "color" | "fit", value: string) =>
    onChange({ ...filters, [key]: filters[key] === value ? undefined : value });
  return (
    <View style={{ gap: space.sm }}>
      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm }}>
        {SORT_OPTIONS.map((s: SearchSort) => (
          <Chip key={s} label={t(`shop.searchFilter.sort.${s}`)} selected={filters.sort === s} onPress={() => set({ sort: s })} />
        ))}
        <Chip label={t("category.filter.title")} onPress={onOpenFilters} />
        <Chip label={t("shop.searchFilter.freeShipping")} selected={filters.freeShipping} onPress={() => set({ freeShipping: !filters.freeShipping })} />
        <Press onPress={() => onChange({ ...EMPTY_FILTERS, q: filters.q })} accessibilityLabel={t("shop.searchFilter.reset")}>
          <Txt variant="caption">{t("shop.searchFilter.reset")}</Txt>
        </Press>
      </ScrollView>
      {facets ? (
        <FacetRow label={t("shop.searchFilter.size")} rows={facets.sizes} selected={filters.size} onPick={(v) => toggle("size", v)} />
      ) : null}
      {facets ? (
        <FacetRow label={t("shop.searchFilter.color")} rows={facets.colors} selected={filters.color} onPick={(v) => toggle("color", v)} />
      ) : null}
      {facets ? (
        <FacetRow label={t("shop.searchFilter.fit")} rows={facets.fits} selected={filters.fit} onPick={(v) => toggle("fit", v)} />
      ) : null}
    </View>
  );
}

function FacetRow({
  label,
  rows,
  selected,
  onPick,
}: {
  label: string;
  rows: { value: string; count: number }[];
  selected: string | undefined;
  onPick: (value: string) => void;
}) {
  if (rows.length === 0) return null;
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: space.sm, alignItems: "center" }}>
      <Txt variant="caption" dim>{label}</Txt>
      {rows.map((r) => (
        <Chip key={r.value} label={`${r.value} (${r.count})`} selected={selected === r.value} onPress={() => onPick(r.value)} />
      ))}
    </ScrollView>
  );
}
