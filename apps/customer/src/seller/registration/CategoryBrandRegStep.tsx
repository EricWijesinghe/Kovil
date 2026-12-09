import { Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listCategories } from "../../api/catalog";
import type { Category } from "../../api/types";
import { useT } from "../../i18n";
import type { RegStepProps } from "./stepProps";

/** s-reg-2: category and brand. Category list failure leaves the chips empty, the step stays usable. */
export function CategoryBrandRegStep({ draft, set }: RegStepProps) {
  const { t, locale } = useT();
  const [categories, setCategories] = useState<Category[]>([]);
  useEffect(() => {
    listCategories(locale).then(setCategories, () => setCategories([]));
  }, [locale]);
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.reg.category.label")}</Txt>
      <View style={styles.row}>
        {categories.map((c) => (
          <Chip key={c.id} label={c.name} selected={draft.categoryId === c.id} onPress={() => { set("categoryId", c.id); set("categorySlug", c.slug); }} />
        ))}
      </View>
      <Field label={t("seller.reg.brand.label")} value={draft.brand} onChangeText={(v) => set("brand", v)} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
