import { Button, Chip, GlassSheet, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { FacetCount } from "../api/search";
import { useT } from "../i18n";
import { EMPTY_FILTERS, type SearchFilters } from "../search/searchFilters";
import { PRICE_BANDS } from "./categoryQuery";

export interface SheetCategory {
  id: string;
  name: string;
}

interface Props {
  visible: boolean;
  filters: SearchFilters;
  sizes: FacetCount[];
  colors: FacetCount[];
  categories: SheetCategory[];
  categoryId: string | undefined;
  mySize: string | null;
  resultCount: number;
  onChange: (next: SearchFilters) => void;
  onPickCategory: (id: string) => void;
  onClose: () => void;
}

/** Filter sheet: category, my size, price, size, colour and free shipping. Changes apply at once; Done shows the result count. */
export function CategoryFilterSheet(props: Props) {
  const { visible, filters, sizes, colors, categories, categoryId, mySize, resultCount, onChange, onPickCategory, onClose } = props;
  const { t } = useT();
  const pick = (key: "size" | "color", value: string) =>
    onChange({ ...filters, [key]: filters[key] === value ? undefined : value });
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.sheet}>
        <Txt variant="title">{t("category.filter.title")}</Txt>
        {categories.length > 0 ? (
          <>
            <Txt variant="caption" dim>
              {t("category.filter.category")}
            </Txt>
            <View style={styles.wrap}>
              {categories.map((c) => (
                <Chip key={c.id} label={c.name} selected={categoryId === c.id} onPress={() => onPickCategory(c.id)} />
              ))}
            </View>
          </>
        ) : null}
        {mySize ? (
          <Chip
            label={`${t("category.filter.mySize")} · ${mySize}`}
            selected={filters.size === mySize}
            onPress={() => onChange({ ...filters, size: filters.size === mySize ? undefined : mySize })}
          />
        ) : null}
        <Txt variant="caption" dim>
          {t("category.filter.size")}
        </Txt>
        <View style={styles.wrap}>
          {sizes.map((s) => (
            <Chip
              key={s.value}
              label={s.value}
              selected={filters.size === s.value}
              onPress={() => pick("size", s.value)}
            />
          ))}
        </View>
        <Txt variant="caption" dim>
          {t("category.filter.color")}
        </Txt>
        <View style={styles.wrap}>
          {colors.map((c) => (
            <Chip
              key={c.value}
              label={c.value}
              selected={filters.color === c.value}
              onPress={() => pick("color", c.value)}
            />
          ))}
        </View>
        <Txt variant="caption" dim>
          {t("category.filter.price")}
        </Txt>
        <View style={styles.wrap}>
          {PRICE_BANDS.map((b) => {
            const bandOn = filters.minPriceKrw === b.minPriceKrw && filters.maxPriceKrw === b.maxPriceKrw;
            return (
              <Chip
                key={b.key}
                label={t(b.key)}
                selected={bandOn}
                onPress={() =>
                  onChange({
                    ...filters,
                    minPriceKrw: bandOn ? undefined : b.minPriceKrw,
                    maxPriceKrw: bandOn ? undefined : b.maxPriceKrw,
                  })
                }
              />
            );
          })}
        </View>
        <Chip
          label={t("shop.searchFilter.freeShipping")}
          selected={filters.freeShipping}
          onPress={() => onChange({ ...filters, freeShipping: !filters.freeShipping })}
        />
        <View style={styles.actions}>
          <Button
            label={t("category.filter.reset")}
            kind="glass"
            onPress={() => onChange({ ...EMPTY_FILTERS, q: filters.q, sort: filters.sort, size: mySize ?? undefined })}
          />
          <Button label={t("category.filter.showResults", { count: resultCount })} onPress={onClose} />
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
