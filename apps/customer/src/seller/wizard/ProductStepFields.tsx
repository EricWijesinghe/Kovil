import { Button, Chip, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import type { Category, Fit } from "../../api/types";
import { useT } from "../../i18n";
import { LIMITS, type ProductWizardDraft } from "./productDraft";

export type DraftSetter = <K extends keyof ProductWizardDraft>(k: K, v: ProductWizardDraft[K]) => void;
interface StepProps { draft: ProductWizardDraft; set: DraftSetter }

const FITS: Fit[] = ["slim", "regular", "relaxed", "oversized"];
const digitsOnly = (s: string) => Number(s.replace(/\D/g, "")) || 0;

/** Photos are https URLs for now: the contract has no upload endpoint. */
export function PhotosStep({ draft, set }: StepProps) {
  const { t } = useT();
  const [url, setUrl] = useState("");
  const add = () => {
    const v = url.trim();
    if (!v) return;
    set("photos", [...draft.photos, v]);
    setUrl("");
  };
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.wizard.photosHint")}</Txt>
      <Field label={t("seller.wizard.photoUrl")} value={url} onChangeText={setUrl} autoCapitalize="none" keyboardType="url" />
      <Button label={t("seller.wizard.addPhoto")} kind="glass" onPress={add} />
      {draft.photos.map((p, i) => (
        <Press key={`${p}-${i}`} accessibilityLabel={t("seller.wizard.removePhoto")}
          onPress={() => set("photos", draft.photos.filter((_, j) => j !== i))}>
          <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
            <Icon name="close" size={12} color={color.textDim} />
            <Txt variant="caption" dim numberOfLines={1}>{p}</Txt>
          </View>
        </Press>
      ))}
    </GlassCard>
  );
}

/** Titles (ko required, en optional), brand, category, price, fit, description. */
export function BasicsStep({ draft, set, categories }: StepProps & { categories: Category[] }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Field label={t("seller.wizard.titleKo")} value={draft.titleKo} onChangeText={(v) => set("titleKo", v)} />
      <Field label={t("seller.wizard.titleEn")} value={draft.titleEn} onChangeText={(v) => set("titleEn", v)} />
      <Field label={t("seller.brand")} value={draft.brand} onChangeText={(v) => set("brand", v)} />
      <Field label={t("seller.price")} value={draft.priceKrw ? String(draft.priceKrw) : ""} keyboardType="number-pad"
        onChangeText={(v) => set("priceKrw", digitsOnly(v))} />
      <Txt variant="caption" dim>{t("seller.category")}</Txt>
      <View style={styles.row}>
        {categories.map((c) => (
          <Chip key={c.id} label={c.name} selected={draft.categoryId === c.id} onPress={() => set("categoryId", c.id)} />
        ))}
      </View>
      <Txt variant="caption" dim>{t("seller.fit")}</Txt>
      <View style={styles.row}>
        {FITS.map((f) => <Chip key={f} label={t(`shop.fit.${f}`)} selected={draft.fit === f} onPress={() => set("fit", f)} />)}
      </View>
      <Field label={t("seller.wizard.description")} value={draft.description} onChangeText={(v) => set("description", v)} />
      <Field label={t("seller.wizard.modelInfo")} value={draft.modelInfo} maxLength={LIMITS.modelInfo}
        onChangeText={(v) => set("modelInfo", v)} />
    </GlassCard>
  );
}

/** Origin is the only shipping field the contract carries today. Fee templates are a wiring gap. */
export function ShippingStep({ draft, set }: StepProps) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.wizard.shippingGap")}</Txt>
      <Field label={t("seller.wizard.originCountry")} value={draft.originCountry} autoCapitalize="characters" maxLength={2}
        onChangeText={(v) => set("originCountry", v.replace(/[^a-zA-Z]/g, "").toUpperCase())} />
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
