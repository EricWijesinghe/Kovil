import { Button, Chip, Field, GlassCard, Press, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { createProduct, listCategories } from "../api/catalog";
import type { Category, Fit, NewProductDraft } from "../api/types";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { emptyDraft, validateDraft, type DraftError } from "./validate";

const FITS: Fit[] = ["slim", "regular", "relaxed", "oversized"];
const SIZES = ["XS", "S", "M", "L", "XL"];

/** Create form: basics, fit, and a variant builder (size × colour × stock). Validation runs before submit. */
export function ProductForm() {
  const { t, locale } = useT();
  const { token } = useSession();
  const [categories, setCategories] = useState<Category[]>([]);
  const [draft, setDraft] = useState<NewProductDraft>(emptyDraft);
  const [errors, setErrors] = useState<DraftError[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [colorInput, setColorInput] = useState("");
  useEffect(() => {
    listCategories(locale).then(setCategories, () => setCategories([]));
  }, [locale]);
  const set = <K extends keyof NewProductDraft>(k: K, v: NewProductDraft[K]) => setDraft((d) => ({ ...d, [k]: v }));

  const addVariant = (size: string) => {
    const name = colorInput.trim();
    if (!name) return;
    set("variants", [...draft.variants, { size, color: name, stock: 1 }]);
  };
  const setStock = (i: number, stock: number) =>
    set("variants", draft.variants.map((v, j) => (j === i ? { ...v, stock } : v)));
  const removeVariant = (i: number) => set("variants", draft.variants.filter((_, j) => j !== i));

  const save = async () => {
    const problems = validateDraft(draft);
    setErrors(problems);
    if (problems.length > 0) return;
    setBusy(true);
    setFailed(false);
    try {
      await createProduct(draft, token);
      router.replace("/(seller)/products");
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ gap: space.lg }}>
      <GlassCard strong>
        <Field label={t("seller.title")} value={draft.title} onChangeText={(v) => set("title", v)} />
        <Field label={t("seller.brand")} value={draft.brand} onChangeText={(v) => set("brand", v)} />
        <Field label={t("seller.price")} value={draft.priceKrw ? String(draft.priceKrw) : ""} keyboardType="number-pad"
          onChangeText={(v) => set("priceKrw", Number(v.replace(/\D/g, "")) || 0)} />
        <Txt variant="caption" dim>{t("seller.category")}</Txt>
        <View style={styles.row}>
          {categories.map((c) => <Chip key={c.id} label={c.name} selected={draft.categoryId === c.id} onPress={() => set("categoryId", c.id)} />)}
        </View>
        <Txt variant="caption" dim>{t("seller.fit")}</Txt>
        <View style={styles.row}>
          {FITS.map((f) => <Chip key={f} label={t(`shop.fit.${f}`)} selected={draft.fit === f} onPress={() => set("fit", f)} />)}
        </View>
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg" style={{ fontWeight: "700" }}>{t("seller.variants")}</Txt>
        <Field label={t("seller.colorName")} value={colorInput} onChangeText={setColorInput} />
        <View style={styles.row}>
          {SIZES.map((s) => <Chip key={s} label={s} onPress={() => addVariant(s)} />)}
        </View>
        {draft.variants.map((v, i) => (
          <View key={`${v.size}-${v.color}-${i}`} style={styles.line}>
            <Txt style={{ flex: 1 }}>{v.size} · {v.color}</Txt>
            <Field label={t("seller.stock")} value={String(v.stock)} keyboardType="number-pad" style={{ width: 72 }}
              onChangeText={(s) => setStock(i, Number(s.replace(/\D/g, "")) || 0)} />
            <Press onPress={() => removeVariant(i)} accessibilityLabel={t("seller.removeVariant")}>
              <Txt tone={color.danger}>✕</Txt>
            </Press>
          </View>
        ))}
      </GlassCard>
      {errors.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`seller.error.${e}`)}</Txt>)}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.error.saveFailed")}</Txt> : null}
      <Button label={t("seller.save")} onPress={save} busy={busy} />
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  line: { flexDirection: "row", alignItems: "center", gap: space.sm },
});
