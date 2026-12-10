import { Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { COSMETIC_KEYS, COSMETIC_REQUIRED, SKIN_TYPES, cosmeticMissing } from "./regDraft";
import { toggleValue, type RegStepProps } from "./stepProps";

/** s-reg-cosmetic: full ingredients, expiry, manufacturer, responsible seller, volume (required). */
export function CosmeticRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  const setField = (key: (typeof COSMETIC_KEYS)[number], value: string) => set("cosmetic", { ...draft.cosmetic, [key]: value });
  return (
    <GlassCard strong>
      {COSMETIC_KEYS.map((key) => (
        <Field
          key={key}
          label={`${t(`seller.reg.cosmetic.field.${key}`)}${COSMETIC_REQUIRED.includes(key) ? " *" : ""}`}
          value={draft.cosmetic[key]}
          error={cosmeticMissing(draft, key) ? t(`seller.reg.error.cosmetic.${key}`) : undefined}
          onChangeText={(v) => setField(key, v)}
        />
      ))}
      <View style={{ gap: space.sm }}>
        <Txt variant="caption" dim>{t("seller.reg.cosmetic.field.skinTypes")}</Txt>
        <View style={styles.row}>
          {SKIN_TYPES.map((opt) => (
            <Chip
              key={opt}
              label={t(`seller.reg.cosmetic.skin.${opt}`)}
              selected={draft.skinTypes.includes(opt)}
              onPress={() => set("skinTypes", toggleValue(draft.skinTypes, opt))}
            />
          ))}
        </View>
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
